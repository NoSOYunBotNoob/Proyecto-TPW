// Único archivo de direcciones. Reiniciar Vite después de editar.
export default {
  eureka: 'http://localhost:9099/eureka/',
  discovery: true,
  services: {
    agenda: { name: 'eventoitchAgenda2', fallback: 'http://localhost:9092' },
    inscripciones: { name: 'eventoitchInscripciones2', fallback: 'http://localhost:9091' },
    qr: { name: 'eventoitchQr2', fallback: 'http://localhost:9093' },
    eventos: { name: 'eventoitch-eventos', fallback: 'http://localhost:8083' },
    espacios: { name: 'eventoitch-espacios', fallback: 'http://localhost:8082' },
    usuarios: { name: 'eventoitch-usuarios', fallback: 'http://localhost:7071' },
  },
};
