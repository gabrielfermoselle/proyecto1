// Alta de un cliente por la interfaz: completa el formulario y entra a "Mis pedidos".
// La app permite 5 cuentas por hora desde la misma conexión y la suite crea dos por corrida:
// reiniciar `npm run e2e:servidor` pone el contador en cero.
import fletes.Sesion
import fletes.Web

// Con mayúsculas y espacios alrededor: el servidor normaliza el email.
Sesion.registrar('Necesito un flete', '  ' + Sesion.emailNuevo('Cliente') + ' ', '/cliente')
Web.verTitulo('Mis pedidos')
Web.cerrar()
