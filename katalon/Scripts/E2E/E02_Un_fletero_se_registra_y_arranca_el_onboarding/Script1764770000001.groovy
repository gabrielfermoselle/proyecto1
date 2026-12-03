// Alta de un fletero: después del registro lo lleva a configurar su perfil (onboarding).
import fletes.Sesion
import fletes.Web

Sesion.registrar('Soy fletero', Sesion.emailNuevo('fletero'), '/fletero/onboarding/datos')
Web.verTexto('Configurá tu perfil de fletero')
Web.cerrar()
