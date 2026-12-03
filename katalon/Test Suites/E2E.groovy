import com.kms.katalon.core.annotation.TearDownTestCase

import fletes.Web

/** Cierra el navegador después de cada caso, aunque haya fallado: el siguiente arranca limpio. */
@TearDownTestCase(skipped = false)
def cerrarNavegador() {
	Web.cerrar()
}
