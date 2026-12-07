"use strict";
const form = document.getElementById("formulario");
const resultado = document.getElementById("resultado");
const tokenInput = document.getElementById("token");
const archivo = document.getElementById("imagen");
const boton = document.getElementById("registrar");
const tokenInicial = new URLSearchParams(location.search).get("token");
if (tokenInicial) {
  tokenInput.value = tokenInicial;
  document.getElementById("alternativa").open = true;
  history.replaceState(null, "", location.pathname);
}
function mensaje(texto, error = false) {
  resultado.hidden = false;
  resultado.textContent = texto;
  resultado.style.background = error ? "#fff0ee" : "#e6f6f0";
}
function extraerToken(texto) {
  if (/^[A-Za-z0-9_-]{43}$/.test(texto)) return texto;
  try {
    const url = new URL(texto);
    const token = url.searchParams.get("token") || "";
    if (["http:", "https:"].includes(url.protocol) && /^[A-Za-z0-9_-]{43}$/.test(token)) return token;
  } catch (_) {}
  throw new Error("Pega el token completo o un enlace de QR válido.");
}
form.addEventListener("submit", async (event) => {
  event.preventDefault();
  const estudianteId = Number(document.getElementById("estudiante").value);
  if (!Number.isSafeInteger(estudianteId) || estudianteId <= 0) return mensaje("ID de estudiante inválido.", true);
  boton.disabled = true;
  try {
    let url, options;
    if (archivo.files.length) {
      const imagen = archivo.files[0];
      if (imagen.size > 2 * 1024 * 1024) throw new Error("La imagen supera 2 MB.");
      const body = new FormData();
      body.append("imagen", imagen);
      body.append("estudianteId", String(estudianteId));
      url = "/api/qr/escanear"; options = { method: "POST", body };
    } else {
      url = "/api/qr/validar";
      options = { method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ token: extraerToken(tokenInput.value.trim()), estudianteId }) };
    }
    const bearer = document.getElementById("autorizacion").value.trim().replace(/^Bearer\s+/i, "");
    if (!bearer) throw new Error("Se requiere el token de tu sesión.");
    options.headers = { ...options.headers, Authorization: "Bearer " + bearer };
    const response = await fetch(url, { ...options, cache: "no-store" });
    const data = await response.json();
    if (!response.ok) throw new Error(data.mensaje || "No fue posible registrar la asistencia.");
    mensaje((data.registradaAhora ? "Asistencia registrada." : "Tu asistencia ya estaba registrada.") +
      "\nEvento: " + data.eventoId + "\nFecha: " + data.fechaEvento +
      "\nEntrada: " + data.fechaHoraEntrada + "\nRegistro: " + data.asistenciaId);
  } catch (error) { mensaje(error.message || "No hay conexión con el servicio.", true); }
  finally { boton.disabled = false; }
});


