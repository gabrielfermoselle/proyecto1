package fletes

import groovy.json.JsonSlurper

import com.kms.katalon.core.annotation.Keyword

import internal.GlobalVariable

/**
 * Pedidos HTTP directos a la app, sin navegador, para los tests cortos de la API. No sigue
 * redirecciones: así se puede comprobar el 307 al login.
 */
class Http {
	/** Devuelve [estado: int, headers: Map (claves en minúscula), cuerpo: String]. */
	@Keyword
	static Map get(String ruta, Map<String, String> headers = [:]) {
		HttpURLConnection c = (HttpURLConnection) new URL(GlobalVariable.baseUrl + ruta).openConnection()
		c.setInstanceFollowRedirects(false)
		c.setConnectTimeout(30000)
		// `next dev` compila cada ruta la primera vez que se pide.
		c.setReadTimeout(120000)
		headers.each { k, v -> c.setRequestProperty(k, v) }

		int estado = c.getResponseCode()
		InputStream entrada = estado >= 400 ? c.getErrorStream() : c.getInputStream()
		String cuerpo = entrada != null ? entrada.getText('UTF-8') : ''
		Map<String, String> h = [:]
		c.getHeaderFields().each { k, v -> if (k != null) h[k.toLowerCase()] = v.join(', ') }
		return [estado: estado, headers: h, cuerpo: cuerpo]
	}

	static Object json(Map respuesta) {
		return new JsonSlurper().parseText(respuesta.cuerpo as String)
	}
}
