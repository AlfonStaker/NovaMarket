import { Component, EventEmitter, Input, Output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth';

@Component({
  selector: 'app-sidebar',
  imports: [RouterLink],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.scss'
})
export class Sidebar {

  @Input() activa = '';

  @Output() cerrarSesion = new EventEmitter<void>();

  constructor(public auth: AuthService) {}

  onCerrarSesion(): void {
    this.cerrarSesion.emit();
  }
}