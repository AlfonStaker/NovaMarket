import { HttpErrorResponse } from '@angular/common/http';

/**
 * Convierte cualquier error de HttpClient en un mensaje entendible.
 * `accion` describe lo que se intentaba hacer, por ejemplo "No se pudo guardar el producto".
 */
export function mensajeError(error: unknown, accion: string): string {
  if (!(error instanceof HttpErrorResponse)) {
    return `${accion}. Ocurrió un error inesperado.`;
  }

  if (error.status === 0) {
    return `${accion}. No se pudo conectar con el servidor; verifica que el backend esté corriendo en el puerto 8080.`;
  }

  const detalle = detalleServidor(error);

  switch (error.status) {
    case 400:
    case 409:
    case 422:
      return detalle ?? `${accion}. Los datos enviados no son válidos.`;
    case 401:
      return 'Tu sesión expiró. Inicia sesión nuevamente.';
    case 403:
      return 'No tienes permiso para realizar esta acción (solo administradores).';
    case 404:
      return `${accion}. El registro no existe o ya fue eliminado.`;
    default:
      if (error.status >= 500) {
        return `${accion}. Error interno del servidor (${error.status}). Inténtalo de nuevo.`;
      }
      return detalle ?? `${accion}. Error ${error.status}.`;
  }
}

/** Lee el mensaje que envía Spring Boot (texto plano o JSON con "message"). */
function detalleServidor(error: HttpErrorResponse): string | null {
  const cuerpo = error.error;

  if (typeof cuerpo === 'string' && cuerpo.trim()) {
    return cuerpo.trim();
  }

  if (cuerpo && typeof cuerpo === 'object' && typeof cuerpo.message === 'string' && cuerpo.message.trim()) {
    return cuerpo.message.trim();
  }

  return null;
}