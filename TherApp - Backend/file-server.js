const express = require('express');
const path = require('path');
const cors = require('cors');

const app = express();
const PORT = 5000;

// Configurar CORS para permitir solicitudes desde el frontend
app.use(cors({
  origin: 'http://localhost:4200', // Permitir solo solicitudes desde el frontend
  methods: ['GET'], // Permitir solo solicitudes GET
  allowedHeaders: ['Content-Type', 'Authorization'], // Encabezados permitidos
  credentials: true, // Permitir credenciales si es necesario
}));

// Ruta para servir archivos estáticos desde la carpeta "uploads"
app.use('/api/multimedia/files', express.static(path.join(__dirname, 'uploads')));

// Ruta de prueba
app.get('/', (req, res) => {
  res.send('Servidor de archivos funcionando correctamente.');
});

// Iniciar el servidor
app.listen(PORT, () => {
  console.log(`Servidor de archivos ejecutándose en http://localhost:${PORT}`);
});