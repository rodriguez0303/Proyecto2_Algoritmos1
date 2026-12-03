"use strict";

const vistas = {
  inventario: ["Inventario local", "api/inventario"],
  catalogo: ["Catálogo global", "api/catalogo"],
  pedidos: ["Historial de pedidos", "api/pedidos"],
  pendientes: ["Pedidos pendientes", "api/pedidos/pendientes"],
  rutas: ["Rutas programadas", "api/rutas"],
  entregas: ["Entregas pendientes", "api/entregas"],
  ventas: ["Historial de ventas", "api/ventas"],
  estadisticas: ["Estadísticas de ventas", "api/estadisticas"]
};

let vistaActual = "inventario";
const base = new URL("./", window.location.href);
const $ = (id) => document.getElementById(id);

async function solicitar(ruta, opciones = {}) {
  const url = new URL(ruta, base);
  const res = await fetch(url, { cache: "no-store", ...opciones });
  let respuesta;
  try {
    respuesta = await res.json();
  } catch {
    throw new Error("El servidor no devolvió una respuesta JSON válida.");
  }
  if (!respuesta || typeof respuesta.codigo !== "number") {
    throw new Error("Formato de respuesta inesperado.");
  }
  if (!res.ok) {
    const detalle = respuesta.datos?.resultado;
    throw new Error(detalle || respuesta.mensaje || ("Error HTTP " + res.status));
  }
  return respuesta;
}

async function estadoServidor() {
  const punto = $("punto");
  try {
    const respuesta = await solicitar("api/estado");
    $("estado").textContent = respuesta.datos?.estado === "activo"
      ? "Servidor de sede conectado"
      : "Estado desconocido";
    punto.className = "punto ok";
  } catch {
    $("estado").textContent = "Servidor desconectado";
    punto.className = "punto error";
  }
}

async function mostrarVista(nombre) {
  if (!vistas[nombre]) return;
  vistaActual = nombre;
  const [titulo, ruta] = vistas[nombre];
  $("tituloConsulta").textContent = titulo;
  document.querySelectorAll(".pestañas [data-ver]").forEach((boton) => {
    boton.setAttribute("aria-pressed", String(boton.dataset.ver === nombre));
  });
  const salida = $("datosConsulta");
  salida.textContent = "Consultando " + titulo.toLowerCase() + "…";
  try {
    const respuesta = await solicitar(ruta);
    if (vistaActual === nombre) {
      salida.textContent = respuesta.datos?.resultado || "No hay información para mostrar.";
    }
  } catch (error) {
    if (vistaActual === nombre) {
      salida.textContent = "No se pudo consultar: " + error.message;
    }
  }
}

function resultadoFormulario(id, texto, esError) {
  const destino = $(id);
  destino.hidden = false;
  destino.className = esError ? "resultado error" : "resultado";
  destino.textContent = texto;
}

// Vista que se refresca después de cada formulario.
const vistaTrasEnvio = {
  "api/pedidos": "pedidos",
  "api/pedidos/cancelar": "pedidos",
  "api/productos": "inventario",
  "api/inventario/unidades": "inventario"
};

async function enviarFormulario(evento, ruta, idResultado) {
  evento.preventDefault();
  const form = evento.currentTarget;
  const boton = form.querySelector("button[type=submit]");
  boton.disabled = true;
  const original = boton.textContent;
  boton.textContent = "Procesando…";
  try {
    const campos = new URLSearchParams(new FormData(form));
    const respuesta = await solicitar(ruta, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8" },
      body: campos.toString()
    });
    resultadoFormulario(idResultado,
      respuesta.datos?.resultado || respuesta.mensaje, false);
    await mostrarVista(vistaTrasEnvio[ruta] || "entregas");
  } catch (error) {
    resultadoFormulario(idResultado, error.message, true);
  } finally {
    boton.textContent = original;
    boton.disabled = false;
  }
}

document.querySelectorAll("[data-ver]").forEach((boton) => {
  boton.addEventListener("click", () => mostrarVista(boton.dataset.ver));
});

$("refrescar").addEventListener("click", () => mostrarVista(vistaActual));
$("actualizarTodo").addEventListener("click", async () => {
  await Promise.all([estadoServidor(), mostrarVista(vistaActual)]);
});

$("formPedido").addEventListener("submit",
  (evento) => enviarFormulario(evento, "api/pedidos", "resultadoPedido"));
$("formCancelar").addEventListener("submit", (evento) => {
  const id = evento.currentTarget.elements.id.value.trim();
  if (!window.confirm("¿Cancelar el pedido " + id + " y liberar sus reservas?")) {
    evento.preventDefault();
    return;
  }
  enviarFormulario(evento, "api/pedidos/cancelar", "resultadoCancelar");
});
$("formEntrega").addEventListener("submit",
  (evento) => enviarFormulario(evento, "api/entregas", "resultadoEntrega"));
$("formProducto").addEventListener("submit",
  (evento) => enviarFormulario(evento, "api/productos", "resultadoProducto"));
$("formUnidades").addEventListener("submit",
  (evento) => enviarFormulario(evento, "api/inventario/unidades", "resultadoUnidades"));

estadoServidor();
mostrarVista("inventario");
