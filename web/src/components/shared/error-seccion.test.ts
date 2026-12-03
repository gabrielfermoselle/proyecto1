import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { ErrorSeccionVista } from "./error-seccion";

describe("pantalla de error de un área", () => {
  it("explica qué pasó, ofrece reintentar o ir al inicio y es un alert", () => {
    const html = renderToStaticMarkup(createElement(ErrorSeccionVista, { codigo: undefined, inicioHref: "/cliente" }));
    expect(html).toContain('role="alert"');
    expect(html).toContain("No pudimos cargar esta sección");
    expect(html).toContain("Reintentar");
    expect(html).toContain('href="/cliente"');
    expect(html).not.toContain("mencioná este código");
  });

  it("muestra el código del error (digest) para buscarlo en los logs, nunca el mensaje", () => {
    const html = renderToStaticMarkup(createElement(ErrorSeccionVista, { codigo: "1234567890", inicioHref: "/admin" }));
    expect(html).toContain("1234567890");
  });

  it("mientras reintenta, el botón queda deshabilitado", () => {
    const html = renderToStaticMarkup(
      createElement(ErrorSeccionVista, { codigo: undefined, inicioHref: "/fletero", reintentando: true }),
    );
    expect(html).toContain("Reintentando…");
    expect(html).toMatch(/<button[^>]*disabled/);
  });
});
