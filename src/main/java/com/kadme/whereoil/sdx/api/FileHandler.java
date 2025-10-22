package com.kadme.whereoil.sdx.api;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.JavaScriptUtils;

import com.kadme.whereoil.sdx.error.NotFoundException;
import com.kadme.whereoil.sdx.error.RemoteServiceException;
import com.kadme.whereoil.sdx.service.FileService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * Handler de service de file
 * 
 * @author MarkoPortatil
 * @version 1.0.0
 * @since 13/08/2025
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileHandler {

	private final FileService fileService;

	private static final Pattern FILENAME_STAR = Pattern.compile("filename\\*=(?:UTF-8''|utf-8'')?([^;]+)");
	private static final Pattern FILENAME_QUOTED = Pattern.compile("filename=\"?([^\";]+)\"?");

	/**
	 * Metodo que ehcuta el archivo
	 * @param {@link ServerRequest}
	 * @return
	 */
	public Mono<ServerResponse> handle(ServerRequest req) {
	    String projectId = req.pathVariable("projectId");
	    String fileId = req.pathVariable("fileId");
	    boolean redirect = req.queryParam("mode").map("redirect"::equalsIgnoreCase).orElse(false);

	    if (!redirect) {
	        // También podrías devolver HTML aquí si lo prefieres
	        return ServerResponse.badRequest()
	            .contentType(MediaType.TEXT_HTML)
	            .bodyValue(errorHtml(
	                400,
	                "Solicitud inválida",
	                "Debe especificar <code>mode=redirect</code> para obtener la URL de descarga.",
	                projectId,
	                fileId
	            ));
	    }

	    return fileService.resolveFileUrl(projectId, fileId)
	        .flatMap(url -> {
	            String safeUrl = JavaScriptUtils.javaScriptEscape(url);
            
	            String html = """
	                <!doctype html>
	                <html lang="es">
	                <head>
	                  <meta charset="utf-8">
	                  <title>Descargando archivo…</title>
	                  <meta name="viewport" content="width=device-width, initial-scale=1">
	                  <style>
	                    :root{color-scheme:light dark}
	                    body{font-family:system-ui,Segoe UI,Roboto,Helvetica,Arial,sans-serif;margin:2rem;line-height:1.4}
	                    a.btn{display:inline-block;padding:.6rem 1rem;border-radius:.6rem;border:1px solid #ccc;text-decoration:none}
	                    small{color:#666}
	                  </style>
	                </head>
	                <body>
	                  <h1>Descargando archivo…</h1>
	                  <p>La descarga debería comenzar automáticamente.</p>
	                  <p><a class="btn" id="link" href="%1$s" target="_self" rel="noopener" onclick="setTimeout(() => window.close(), 1000)">Abrir archivo</a></p>
	                  <small>Proyecto: %2$s · Archivo: %3$s</small>

	                  <script>
	                    (function(){
	                      const u = "%1$s";
	                        window.open(u, "_self", "noopener");
	                        setTimeout(() => window.close(), 3000);
	                    })();
	                  </script>

	                  <noscript>
	                    JavaScript está deshabilitado. Usa el enlace de arriba para abrir el archivo.
	                  </noscript>
	                </body>
	                </html>
	                """.formatted(safeUrl,
	                              HtmlUtils.htmlEscape(projectId),
	                              HtmlUtils.htmlEscape(fileId));

	            // Si quieres abrir PDFs con redirect 307 (mantiene método GET):
	            if (safeUrl.toLowerCase().contains(".pdf")) {
	                return ServerResponse.temporaryRedirect(URI.create(url)) // usa la variable correcta
	                    .build();
	            } else {
	                return ServerResponse.ok()
	                    .contentType(MediaType.TEXT_HTML)
	                    .headers(h -> {
	                        h.setCacheControl("no-store, no-cache, must-revalidate, max-age=0");
	                        h.add("Pragma", "no-cache");
	                    })
	                    .bodyValue(html);
	            }
	        })
	        // === HTML controlado para 404 (archivo no encontrado) ===
	        .onErrorResume(NotFoundException.class, e ->
	            ServerResponse.status(HttpStatus.NOT_FOUND)
	                .contentType(MediaType.TEXT_HTML)
	                .headers(h -> {
	                    h.setCacheControl("no-store, no-cache, must-revalidate, max-age=0");
	                    h.add("Pragma", "no-cache");
	                })
	                .bodyValue(errorHtml(
	                    404,
	                    "Archivo no encontrado",
	                    // Mensaje legible + detalles
	                    e.getMessage() != null && !e.getMessage().isBlank()
	                        ? HtmlUtils.htmlEscape(e.getMessage())
	                        : "No se encontraron URLs de descarga para el archivo solicitado.",
	                    projectId,
	                    fileId
	                ))
	        )
	        // === HTML controlado para errores del upstream SDX (5xx o 4xx mapeados) ===
	        .onErrorResume(RemoteServiceException.class, e -> {
	            int upstream = e.getStatus();
	            HttpStatus status = (upstream >= 500 && upstream < 600)
	                ? HttpStatus.BAD_GATEWAY   // 5xx upstream → 502
	                : HttpStatus.BAD_REQUEST;   // 4xx (si llegara) → 400

	            return ServerResponse.status(status)
	                .contentType(MediaType.TEXT_HTML)
	                .headers(h -> {
	                    h.setCacheControl("no-store, no-cache, must-revalidate, max-age=0");
	                    h.add("Pragma", "no-cache");
	                })
	                .bodyValue(errorHtml(
	                    status.value(),
	                    "Error consultando el repositorio de archivos",
	                    "El servicio remoto respondió con estado " + upstream + ". " +
	                    HtmlUtils.htmlEscape(
	                        (e.getMessage() == null || e.getMessage().isBlank())
	                            ? ""
	                            : e.getMessage()
	                    ),
	                    projectId,
	                    fileId
	                ));
	        })
	        // === HTML controlado para cualquier otro error inesperado ===
	        .onErrorResume(e ->
	            ServerResponse.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .contentType(MediaType.TEXT_HTML)
	                .headers(h -> {
	                    h.setCacheControl("no-store, no-cache, must-revalidate, max-age=0");
	                    h.add("Pragma", "no-cache");
	                })
	                .bodyValue(errorHtml(
	                    500,
	                    "Error inesperado",
	                    HtmlUtils.htmlEscape(
	                        (e.getMessage() == null || e.getMessage().isBlank())
	                            ? "Ocurrió un error no controlado al intentar resolver el archivo."
	                            : e.getMessage()
	                    ),
	                    projectId,
	                    fileId
	                ))
	        );
	}

	/**
	 * Metodo para extraer el archivo
	 * @param contentDisposition
	 * @param url
	 * @return
	 */
	private static String extractFilename(String contentDisposition, String url) {
		try {
			if (contentDisposition != null) {
				Matcher mStar = FILENAME_STAR.matcher(contentDisposition);
				if (mStar.find()) {
					return URLDecoder.decode(mStar.group(1), StandardCharsets.UTF_8.name());
				}
				Matcher mQuoted = FILENAME_QUOTED.matcher(contentDisposition);
				if (mQuoted.find())
					return mQuoted.group(1);
			}
			String path = URI.create(url).getPath();
			if (path != null) {
				String last = path.substring(path.lastIndexOf('/') + 1);
				return URLDecoder.decode(last, StandardCharsets.UTF_8.name());
			}
		} catch (Exception ignore) {
		}
		return null;
	}
	
	/**
	 * Plantilla compacta para páginas de error HTML.
	 */
	private static String errorHtml(int status, String title, String message, String projectId, String fileId) {
	    String p = HtmlUtils.htmlEscape(projectId == null ? "" : projectId);
	    String f = HtmlUtils.htmlEscape(fileId == null ? "" : fileId);
	    String msg = message == null ? "" : message;

	    return """
	        <!doctype html>
	        <html lang="es">
	        <head>
	          <meta charset="utf-8">
	          <title>%1$s</title>
	          <meta name="viewport" content="width=device-width, initial-scale=1">
	          <meta http-equiv="Cache-Control" content="no-store" />
	          <style>
	            :root{color-scheme:light dark}
	            body{font-family:system-ui,Segoe UI,Roboto,Helvetica,Arial,sans-serif;margin:2rem;line-height:1.5}
	            .card{border:1px solid #d0d7de;border-radius:12px;padding:1.2rem;}
	            h1{margin:.2rem 0 1rem 0;font-size:1.6rem}
	            .muted{color:#666}
	            code,pre{background:#f6f8fa;border:1px solid #eaeef2;border-radius:6px;padding:.2rem .4rem}
	            .row{margin:.6rem 0}
	            a.btn{display:inline-block;margin-top:.8rem;padding:.6rem 1rem;border:1px solid #ccc;border-radius:.6rem;text-decoration:none}
	          </style>
	        </head>
	        <body>
	          <div class="card">
	            <h1>%1$s</h1>
	            <div class="row"><strong>Estado:</strong> %2$d</div>
	            <div class="row"><strong>Proyecto:</strong> <code>%3$s</code></div>
	            <div class="row"><strong>Archivo:</strong> <code>%4$s</code></div>
	            <div class="row"><strong>Detalle:</strong> <span class="muted">%5$s</span></div>
	            <a class="btn" rel="noopener" onclick="setTimeout(() => window.close(), 1000)">Cerrar</a>
	          </div>
	          
	          <script>
                (function(){
                    setTimeout(() => window.close(), 3000);
                })();
              </script>

              <noscript>
                JavaScript está deshabilitado. Usa el enlace de arriba para abrir el archivo.
              </noscript>
	          
	        </body>
	        </html>
	        """.formatted(
	            HtmlUtils.htmlEscape(title),
	            status,
	            p,
	            f,
	            msg
	        );
	}
}