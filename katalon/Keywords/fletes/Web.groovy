package fletes

import org.openqa.selenium.By
import org.openqa.selenium.JavascriptExecutor
import org.openqa.selenium.Keys
import org.openqa.selenium.WebDriver
import org.openqa.selenium.WebElement

import com.kms.katalon.core.annotation.Keyword
import com.kms.katalon.core.testobject.SelectorMethod
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.util.KeywordUtil
import com.kms.katalon.core.webui.driver.DriverFactory
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI

import internal.GlobalVariable

/**
 * Atajos sobre WebUI para escribir los tests como los lee una persona: por la etiqueta de un
 * campo, el texto de un botón o lo que se ve en la pantalla. No hace falta el Object Repository.
 *
 * Next.js pinta la página en el servidor y después la "hidrata": un clic antes de eso no hace
 * nada. Por eso los clics esperan a que el elemento esté visible y habilitado, y clicHasta()
 * repite el clic hasta que aparezca lo que tiene que aparecer.
 */
class Web {
	static final int ESPERA = 20

	// ---------- XPath por lo que ve el usuario ----------

	/** Literal XPath seguro aunque el texto tenga comillas simples. */
	static String lit(String s) {
		if (!s.contains("'")) return "'" + s + "'"
		return "concat('" + s.replace("'", "', \"'\", '") + "')"
	}

	/** El control (input, select, textarea) cuya <label for=…> dice exactamente `etiqueta`. */
	static String campo(String etiqueta) {
		return "//*[@id=//label[normalize-space(.)=${lit(etiqueta)}]/@for]"
	}

	static String boton(String texto) {
		return "//button[normalize-space(.)=${lit(texto)} or @aria-label=${lit(texto)}]"
	}

	static String botonQueEmpieza(String texto) {
		return "//button[starts-with(normalize-space(.), ${lit(texto)})]"
	}

	static String enlace(String texto) {
		return "//a[normalize-space(.)=${lit(texto)} or @aria-label=${lit(texto)}]"
	}

	static String enlaceQueContiene(String... textos) {
		return "//a" + textos.collect { "[contains(normalize-space(.), ${lit(it)})]" }.join('')
	}

	/** Tarjeta de opción: un <label> que envuelve un radio solo para lectores de pantalla. */
	static String opcion(String texto) {
		return "//label[.//input[@type='radio']][contains(normalize-space(.), ${lit(texto)})]"
	}

	/**
	 * El elemento más profundo que contiene el texto (aunque esté partido en varias etiquetas).
	 * Empieza con // para poder anidarlo: dialogo("…") + texto("…").
	 */
	static String texto(String t) {
		String c = "contains(normalize-space(.), ${lit(t)})"
		return "//*[not(self::script or self::style or self::title)][${c}][not(*[${c}])]"
	}

	/** Un <dialog> abierto, por su título. */
	static String dialogo(String titulo) {
		return "//dialog[@open][.//h2[normalize-space(.)=${lit(titulo)}]]"
	}

	static TestObject objeto(String xpath) {
		TestObject to = new TestObject(xpath)
		to.setSelectorMethod(SelectorMethod.XPATH)
		to.setSelectorValue(SelectorMethod.XPATH, xpath)
		return to
	}

	// ---------- Navegador ----------

	static WebDriver driver() {
		return DriverFactory.getWebDriver()
	}

	static boolean navegadorAbierto() {
		try {
			driver()
			return true
		} catch (Exception ignored) {
			return false
		}
	}

	/** Abre una ruta de la app (relativa a GlobalVariable.baseUrl). Abre el navegador si hace falta. */
	@Keyword
	static void abrir(String ruta) {
		if (!navegadorAbierto()) {
			WebUI.openBrowser('')
			// Ancho de escritorio: la app es mobile first y en pantallas chicas cambia la navegación.
			WebUI.setViewPortSize(1366, 900)
		}
		WebUI.navigateToUrl(GlobalVariable.baseUrl + ruta)
		esperarCarga()
	}

	@Keyword
	static void recargar() {
		WebUI.refresh()
		esperarCarga()
	}

	@Keyword
	static void cerrar() {
		if (navegadorAbierto()) WebUI.closeBrowser()
	}

	static void esperarCarga() {
		long hasta = System.currentTimeMillis() + ESPERA * 1000L
		while (System.currentTimeMillis() < hasta) {
			if (((JavascriptExecutor) driver()).executeScript('return document.readyState') == 'complete') break
			Thread.sleep(200)
		}
	}

	/**
	 * Espera a que React "hidrate" el elemento (le conecte sus eventos). Antes de eso, lo que se
	 * escribe no llega al formulario y un clic en "Enviar" recarga la página sin hacer nada: con
	 * `next dev`, la primera vez que se abre una página puede tardar varios segundos.
	 */
	static void esperarHidratado(WebElement el, int segundos = 30) {
		long hasta = System.currentTimeMillis() + segundos * 1000L
		while (System.currentTimeMillis() < hasta) {
			if (js("return Object.keys(arguments[0]).some((k) => k.startsWith('__reactProps\$'))", el)) return
			Thread.sleep(250)
		}
		KeywordUtil.markFailedAndStop("La página ${ruta()} no terminó de cargar (React no la hidrató en ${segundos} s)")
	}

	/** Mensajes de error visibles en la pantalla, para explicar por qué falló un paso. */
	static String erroresEnPantalla() {
		List<String> textos = driver().findElements(By.xpath("//*[@role='alert'] | //*[contains(@class, 'text-destructive')]"))
				.findAll { it.isDisplayed() && it.getText().trim() }
				.collect { it.getText().trim().replaceAll(/\s+/, ' ') }
				.unique()
		return textos ? " La pantalla dice: «${textos.join('» «')}»." : ''
	}

	/** Ruta actual con la query, sin el dominio: "/cliente?tab=x". */
	static String ruta() {
		URI u = new URI(driver().getCurrentUrl())
		return u.getRawPath() + (u.getRawQuery() ? '?' + u.getRawQuery() : '')
	}

	@Keyword
	static void esperarRuta(String regex, int segundos = ESPERA) {
		long hasta = System.currentTimeMillis() + segundos * 1000L
		while (System.currentTimeMillis() < hasta) {
			if (ruta() ==~ regex) return
			Thread.sleep(250)
		}
		KeywordUtil.markFailedAndStop("La ruta es ${ruta()} y se esperaba que coincida con ${regex}.${erroresEnPantalla()}")
	}

	// ---------- Esperas y verificaciones ----------

	/** El primer elemento visible que coincide, o null si no aparece en `segundos`. */
	static WebElement visible(String xpath, int segundos = ESPERA) {
		long hasta = System.currentTimeMillis() + segundos * 1000L
		while (true) {
			WebElement el = driver().findElements(By.xpath(xpath)).find { it.isDisplayed() }
			if (el != null || System.currentTimeMillis() >= hasta) return el
			Thread.sleep(250)
		}
	}

	@Keyword
	static WebElement ver(String xpath, int segundos = ESPERA) {
		WebElement el = visible(xpath, segundos)
		if (el == null) KeywordUtil.markFailedAndStop("No se ve en ${ruta()}: ${xpath}.${erroresEnPantalla()}")
		return el
	}

	@Keyword
	static void noVer(String xpath, int segundos = 3) {
		long hasta = System.currentTimeMillis() + segundos * 1000L
		while (System.currentTimeMillis() < hasta) {
			if (visible(xpath, 0) == null) return
			Thread.sleep(250)
		}
		KeywordUtil.markFailedAndStop("Se sigue viendo en ${ruta()}: ${xpath}")
	}

	@Keyword
	static void verTexto(String t, int segundos = ESPERA) {
		ver(texto(t), segundos)
	}

	/** El título principal (h1) dice exactamente `titulo`. */
	@Keyword
	static void verTitulo(String titulo) {
		ver("//h1[normalize-space(.)=${lit(titulo)}]")
	}

	/** Recarga hasta que aparezca `xpath`: lo que pinta el servidor después de una acción. */
	@Keyword
	static void recargarHastaVer(String xpath, int segundos = 30) {
		long hasta = System.currentTimeMillis() + segundos * 1000L
		while (visible(xpath, 3) == null) {
			if (System.currentTimeMillis() >= hasta) KeywordUtil.markFailedAndStop("No apareció después de recargar: ${xpath}")
			recargar()
		}
	}

	// ---------- Acciones ----------

	@Keyword
	static void clic(String xpath, int segundos = ESPERA) {
		long hasta = System.currentTimeMillis() + segundos * 1000L
		WebElement el = ver(xpath, segundos)
		while (!el.isEnabled() && System.currentTimeMillis() < hasta) {
			Thread.sleep(250)
			el = ver(xpath, 1)
		}
		esperarHidratado(el)
		js("arguments[0].scrollIntoView({block: 'center'})", el)
		try {
			el.click()
		} catch (Exception tapado) {
			// Otro elemento (una barra fija) tapa el botón: se hace el clic por JavaScript.
			js('arguments[0].click()', el)
		}
	}

	/** Repite el clic hasta que se vea `esperado`: un clic antes de hidratar no hace nada. */
	@Keyword
	static void clicHasta(String xpath, String esperado, int segundos = 30) {
		long hasta = System.currentTimeMillis() + segundos * 1000L
		while (true) {
			if (visible(esperado, 0) != null) return
			clic(xpath)
			if (visible(esperado, 3) != null) return
			if (System.currentTimeMillis() >= hasta) KeywordUtil.markFailedAndStop("Después de tocar ${xpath} no apareció ${esperado}")
		}
	}

	@Keyword
	static void escribir(String xpath, String valor) {
		WebElement el = ver(xpath)
		esperarHidratado(el)
		el.sendKeys(Keys.chord(Keys.CONTROL, 'a'), Keys.DELETE)
		el.sendKeys(valor)
	}

	/** Escribe y espera que el botón se habilite (si no, la página no hidrató: vuelve a escribir). */
	@Keyword
	static void escribirHastaHabilitar(String xpathCampo, String valor, String xpathBoton, int segundos = 30) {
		long hasta = System.currentTimeMillis() + segundos * 1000L
		while (true) {
			escribir(xpathCampo, valor)
			Thread.sleep(500)
			WebElement b = visible(xpathBoton, 2)
			if (b != null && b.isEnabled()) return
			if (System.currentTimeMillis() >= hasta) KeywordUtil.markFailedAndStop("El botón ${xpathBoton} no se habilitó")
		}
	}

	@Keyword
	static void elegir(String xpathSelect, String valor) {
		WebUI.selectOptionByValue(objeto(xpathSelect), valor, false)
	}

	/** Ejecuta JavaScript en la página y devuelve el resultado. */
	static Object js(String script, Object... args) {
		return ((JavascriptExecutor) driver()).executeScript(script, args)
	}
}
