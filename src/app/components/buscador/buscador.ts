import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-buscador',
  templateUrl: './buscador.html',
  styleUrl: './buscador.scss'
})
export class Buscador {

  @Input() placeholder = 'Buscar...';
  @Input() valor = '';

  @Output() buscar = new EventEmitter<string>();

  onInput(evento: Event): void {
    const texto = (evento.target as HTMLInputElement).value;
    this.buscar.emit(texto);
  }
}