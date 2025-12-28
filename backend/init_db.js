const mysql = require('mysql2/promise');

const dbConfig = {
  user: 'user',
  password: '123456',
  database: 'user_db',
  socketPath: '/var/run/mysqld/mysqld.sock'
};

const createTablesSql = [
  `
  CREATE TABLE IF NOT EXISTS daily_moods (
      date DATE PRIMARY KEY COMMENT '记录日期，格式 YYYY-MM-DD',
      emoji VARCHAR(20) NOT NULL COMMENT '当日整体心情 Emoji',
      summary TEXT COMMENT '当日总结(可选)',
      created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
      updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
  ) COMMENT='每日心情总结表';
  `,
  `
  CREATE TABLE IF NOT EXISTS moments (
      id INT AUTO_INCREMENT PRIMARY KEY,
      content TEXT COMMENT '想法内容',
      image_url VARCHAR(512) COMMENT '图片存储路径或URL',
      emoji VARCHAR(20) COMMENT '当下的心情 Emoji',
      created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
      INDEX idx_created_at (created_at)
  ) COMMENT='碎片想法记录表';
  `
];

async function initDb() {
  try {
    const connection = await mysql.createConnection(dbConfig);
    console.log('Connected to MySQL via socket.');

    for (const sql of createTablesSql) {
      await connection.query(sql);
      console.log('Executed SQL:', sql.trim().split('\n')[0] + '...');
    }

    console.log('Database tables initialized successfully.');
    await connection.end();
  } catch (error) {
    console.error('Error initializing database:', error);
    process.exit(1);
  }
}

initDb();
