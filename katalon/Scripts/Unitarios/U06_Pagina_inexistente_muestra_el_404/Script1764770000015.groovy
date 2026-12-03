// Una dirección que no existe responde 404 y muestra una página con un enlace al inicio.
import fletes.Http
import fletes.Web

assert Http.get('/esta-pagina-no-existe').estado == 404

Web.abrir('/esta-pagina-no-existe')
Web.ver("//*[self::h1 or self::h2][normalize-space(.)='No encontramos esa página']")
Web.ver(Web.enlace('Ir al inicio'))
Web.cerrar()
