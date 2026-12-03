// El registro avisa cuando las dos contraseñas no coinciden, sin crear la cuenta.
import fletes.Sesion
import fletes.Web

Sesion.completarRegistro('Necesito un flete', Sesion.emailNuevo('distintas'), 'ClaveSegura1', 'ClaveSegura2')
Web.verTexto('Las contraseñas no coinciden')
Web.esperarRuta('/registro.*')
Web.cerrar()
