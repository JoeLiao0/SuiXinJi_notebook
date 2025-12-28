const express = require('express');
const mysql = require('mysql2/promise');
const cors = require('cors');
const bodyParser = require('body-parser');
const multer = require('multer');
const path = require('path');
const fs = require('fs');

const app = express();
const PORT = 3000;

// Middleware
app.use(cors());
app.use(bodyParser.json());
app.use('/uploads', express.static(path.join(__dirname, 'uploads')));

// Database Connection
const dbConfig = {
    user: 'user',
    password: '123456',
    database: 'user_db',
    socketPath: '/var/run/mysqld/mysqld.sock',
    waitForConnections: true,
    connectionLimit: 10,
    queueLimit: 0
};

const pool = mysql.createPool(dbConfig);

// Multer Setup for Image Uploads
const storage = multer.diskStorage({
    destination: (req, file, cb) => {
        cb(null, 'uploads/');
    },
    filename: (req, file, cb) => {
        const uniqueSuffix = Date.now() + '-' + Math.round(Math.random() * 1E9);
        cb(null, uniqueSuffix + path.extname(file.originalname));
    }
});
const upload = multer({ storage: storage });

// Routes

// 1. Get Monthly Moods
// Query params: month (YYYY-MM)
app.get('/api/moods', async (req, res) => {
    try {
        const { month } = req.query;
        if (!month) {
            return res.status(400).json({ error: 'Month parameter (YYYY-MM) is required' });
        }
        
        // Construct query to filter by month
        const [rows] = await pool.query(
            'SELECT * FROM daily_moods WHERE DATE_FORMAT(date, "%Y-%m") = ?',
            [month]
        );
        res.json(rows);
    } catch (err) {
        console.error(err);
        res.status(500).json({ error: err.message });
    }
});

// 2. Set/Update Daily Mood
app.post('/api/moods', async (req, res) => {
    try {
        const { date, emoji, summary } = req.body;
        if (!date || !emoji) {
            return res.status(400).json({ error: 'Date and emoji are required' });
        }

        // Upsert (Insert or Update)
        const [result] = await pool.query(
            `INSERT INTO daily_moods (date, emoji, summary) 
             VALUES (?, ?, ?) 
             ON DUPLICATE KEY UPDATE emoji = VALUES(emoji), summary = VALUES(summary)`,
            [date, emoji, summary || null]
        );
        
        res.json({ message: 'Mood saved', id: result.insertId });
    } catch (err) {
        console.error(err);
        res.status(500).json({ error: err.message });
    }
});

// 3. Get Moments (Daily or All)
// Query params: date (YYYY-MM-DD, optional)
app.get('/api/moments', async (req, res) => {
    try {
        const { date } = req.query;
        let query = 'SELECT * FROM moments';
        let params = [];

        if (date) {
            query += ' WHERE DATE(created_at) = ?';
            params.push(date);
        }
        
        query += ' ORDER BY created_at DESC';

        const [rows] = await pool.query(query, params);
        res.json(rows);
    } catch (err) {
        console.error(err);
        res.status(500).json({ error: err.message });
    }
});

// 4. Create New Moment (with optional image)
app.post('/api/moments', upload.single('image'), async (req, res) => {
    try {
        const { content, emoji } = req.body;
        const image_url = req.file ? `/uploads/${req.file.filename}` : null;

        if (!content && !image_url && !emoji) {
             return res.status(400).json({ error: 'At least one of content, image, or emoji is required' });
        }

        const [result] = await pool.query(
            'INSERT INTO moments (content, image_url, emoji) VALUES (?, ?, ?)',
            [content || null, image_url, emoji || null]
        );

        res.json({ message: 'Moment created', id: result.insertId, image_url });
    } catch (err) {
        console.error(err);
        res.status(500).json({ error: err.message });
    }
});

// 5. Get Mood Stats (Optional)
// Query params: month (YYYY-MM)
app.get('/api/stats/moods', async (req, res) => {
     try {
        const { month } = req.query;
        if (!month) {
            return res.status(400).json({ error: 'Month parameter (YYYY-MM) is required' });
        }

        const [rows] = await pool.query(
            `SELECT emoji, COUNT(*) as count 
             FROM daily_moods 
             WHERE DATE_FORMAT(date, "%Y-%m") = ?
             GROUP BY emoji`,
            [month]
        );
        res.json(rows);
    } catch (err) {
        console.error(err);
        res.status(500).json({ error: err.message });
    }
});

app.listen(PORT, () => {
    console.log(`Server running on http://localhost:${PORT}`);
});
