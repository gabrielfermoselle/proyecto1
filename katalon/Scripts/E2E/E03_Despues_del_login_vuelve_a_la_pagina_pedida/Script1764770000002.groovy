// Sin sesión, una página privada pide el login y, después de entrar, vuelve a esa página.
import fletes.Web

Web.abrir('/cliente/nuevo')
Web.esperarRuta('/login\\?callbackUrl=%2Fcliente%2Fnuevo')
Web.escribir(Web.campo('Email'), 'ana@demo.test')
Web.escribir(Web.campo('Contraseña'), 'Demo1234')
Web.clic(Web.boton('Ingresar'))

Web.esperarRuta('/cliente/nuevo')
Web.verTexto('¿Qué necesitás mover?')
Web.cerrar()
