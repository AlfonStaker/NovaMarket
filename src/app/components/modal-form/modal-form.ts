import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-modal-form',
  templateUrl: './modal-form.html',
  styleUrl: './modal-form.scss'
})
export class ModalForm {

  @Input() titulo = '';
  @Input() textoGuardar = 'Guardar';
  @Input() deshabilitado = false;

  @Output() guardar = new EventEmitter<void>();
  @Output() cancelar = new EventEmitter<void>();
}