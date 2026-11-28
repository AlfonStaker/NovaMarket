import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-alerta-error',
  templateUrl: './alerta-error.html',
  styleUrl: './alerta-error.scss'
})
export class AlertaError {

  // Padre -> Hijo: texto del error (si está vacío no se muestra nada)
  @Input() mensaje = '';

  // Hijo -> Padre: el usuario cerró el aviso
  @Output() cerrar = new EventEmitter<void>();
}