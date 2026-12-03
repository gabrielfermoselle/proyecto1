package fletes

import com.kms.katalon.core.annotation.Keyword
import com.kms.katalon.core.util.KeywordUtil
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI

import internal.GlobalVariable

/** Cuentas del seed de demo (web/prisma/seed.ts) y cómo entrar y salir con ellas. */
class Sesion {
	/** Cada cuenta con el área a la que entra después del login. */
	static final Map<String, Map<String, String>> CUENTAS = [
		ana       : [email: 'ana@demo.test', area: '/cliente'],
		florencia : [email: 'florencia@demo.test', area: '/cliente'],
		valeria   : [email: 'valeria@demo.test', area: '/cliente'],
		carlos    : [email: 'carlos@demo.test', area: '/fletero'],
		admin     : [email: 'admin@demo.test', area: '/admin'],
	]

	@Keyword
	static void ingresar(String email, String clave = GlobalVariable.claveDemo) {
		Web.abrir('/login')
		Web.escribir(Web.campo('Email'), email)
		Web.escribir(Web.campo('Contraseña'), clave)
		Web.clic(Web.boton('Ingresar'))
	}

	/** Entra con una cuenta del seed y espera a llegar a su área. */
	@Keyword
	static void ingresarComo(String cuenta) {
		Map<String, String> c = CUENTAS[cuenta]
		if (c == null) throw new IllegalArgumentException("No hay una cuenta de demo llamada ${cuenta}")
		ingresar(c.email)
		Web.esperarRuta("${c.area}(/.*)?")
	}

	/**
	 * Completa el formulario de registro y toca "Crear cuenta". `rol` es el texto de la tarjeta:
	 * 'Necesito un flete' o 'Soy fletero'.
	 */
	@Keyword
	static void completarRegistro(String rol, String email, String clave, String repetida = clave) {
		Web.abrir('/registro')
		Web.clic(Web.opcion(rol))
		Web.escribir(Web.campo('Nombre'), 'Prueba')
		Web.escribir(Web.campo('Apellido'), 'Katalon')
		Web.escribir(Web.campo('Email'), email)
		Web.escribir(Web.campo('Contraseña'), clave)
		Web.escribir(Web.campo('Repetí la contraseña'), repetida)
		Web.clic(Web.boton('Crear cuenta'))
	}

	/** Email que no existe todavía: cada corrida crea cuentas nuevas. */
	static String emailNuevo(String prefijo) {
		return "${prefijo}.${System.currentTimeMillis()}@katalon.test"
	}

	/**
	 * Crea una cuenta y espera a entrar en `destino`. La app permite 5 cuentas por hora desde la
	 * misma conexión: si se llegó al límite, el error lo dice y explica cómo seguir.
	 */
	@Keyword
	static void registrar(String rol, String email, String destino) {
		completarRegistro(rol, email, 'ClaveSegura1')
		long hasta = System.currentTimeMillis() + 45000L
		while (System.currentTimeMillis() < hasta) {
			if (Web.ruta() ==~ destino) return
			if (Web.visible(Web.texto('Se crearon muchas cuentas'), 0) != null) {
				KeywordUtil.markFailedAndStop(
					'La app no deja crear más cuentas: permite 5 por hora desde la misma conexión. ' +
					'Reiniciá `npm run e2e:servidor` (vuelve a cargar el seed y pone el contador en cero) o esperá una hora.')
			}
			Thread.sleep(250)
		}
		Web.esperarRuta(destino, 0)
	}

	/** Cambia de persona en el mismo navegador: borra las cookies de la sesión y entra con otra. */
	@Keyword
	static void cambiarA(String cuenta) {
		WebUI.deleteAllCookies()
		ingresarComo(cuenta)
	}
}
