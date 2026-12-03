// El registro valida en el formulario una contraseña de menos de 8 caracteres, sin crear la cuenta.
import fletes.Sesion
import fletes.Web

Sesion.completarRegistro('Necesito un flete', Sesion.emailNuevo('corta'), 'corta')
Web.verTexto('Usá al menos 8 caracteres')
Web.esperarRuta('/registro.*')
Web.cerrar()
