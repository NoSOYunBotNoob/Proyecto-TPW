import { Component } from 'react';
import EstadoVista from './EstadoVista';

// React requiere un límite de clase para errores de renderizado y de carga de rutas.
export default class LimiteError extends Component {
  state = {
    fallo: false
  };
  static getDerivedStateFromError() {
    return {
      fallo: true
    };
  }
  render() {
    if (this.state.fallo) return <EstadoVista error titulo='No se pudo abrir esta sección' mensaje='Comprueba tu conexión y vuelve a cargar la página.' onReintentar={() => window.location.reload()} />;
    return this.props.children;
  }
}
