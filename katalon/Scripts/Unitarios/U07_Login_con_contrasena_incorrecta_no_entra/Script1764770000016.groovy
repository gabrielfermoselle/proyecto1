// Con la contraseña incorrecta, el login muestra el error y no entra.
import fletes.Sesion
import fletes.Web

Sesion.ingresar('ana@demo.test', 'incorrecta')
Web.verTexto('El email o la contraseña no son correctos.')
Web.esperarRuta('/login.*')
Web.cerrar()
