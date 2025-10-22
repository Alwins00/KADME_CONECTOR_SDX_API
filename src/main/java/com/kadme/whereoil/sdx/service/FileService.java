package com.kadme.whereoil.sdx.service;

import java.net.URI;
import java.time.Duration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;

import com.kadme.whereoil.sdx.config.SdxProperties;
import com.kadme.whereoil.sdx.error.NotFoundException;
import com.kadme.whereoil.sdx.error.RemoteServiceException;
import com.kadme.whereoil.sdx.model.RetrieveUrlsResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

/**
 * Clase del servicio de file
 * 
 * @author MarkoPortatil
 * @version 1.0.0
 * @since 13/08/2025
 */

@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

  private final WebClient sdxWebClient;
  private final SdxProperties sdxProps;
  private final TokenService tokenService;

  /**
   * Resuelve la URL real del archivo desde SDX (RetrieveFileURLs).
   * @param projectId
   * @param fileId
   * @return
   */
  public Mono<String> resolveFileUrl(String projectId, String fileId) {
    final String path = sdxProps.filesRetrieveUrlTemplate().replace("{fileId}", fileId);

    log.debug("Resolviendo URL SDX fileId={} projectId={} pathTemplate={}", fileId, projectId, path);

    return tokenService.getAccessToken()
        .flatMap(token ->
            sdxWebClient.get()
                .uri(b -> b.path(path)
                           .queryParam("$count", "true")
                           .build(fileId))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("SPFConfigUID", projectId)
                .header("SPFCreateConfigUID", projectId)
                .header("SPFQueryConfigUID", projectId)
                .header("SPFQuerySelectedConfigOnly", "false")
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .bodyToMono(RetrieveUrlsResponse.class)
        )
        .flatMap(res -> {
          var list = res.value() != null ? res.value() : java.util.Collections.<RetrieveUrlsResponse.FileValue>emptyList();
          if (list.isEmpty()) return Mono.error(new NotFoundException("SDX no retornó URLs para " + fileId));
          String url = list.get(0).URL();
          if (!StringUtils.hasText(url)) return Mono.error(new NotFoundException("URL vacía en respuesta SDX para " + fileId));
          log.debug("URL resuelta para {}: {}", fileId, url);
          return Mono.just(url);
        })
        .doOnError(e -> log.error("Error resolviendo URL de archivo {} en proyecto {}", fileId, projectId, e));
  }

  /**
   * GET directo a la URL resuelta. Incluye Bearer, sigue 3xx y valida 2xx
   * 
   * @param projectId
   * @param fileId
   * @return
   */
  public Mono<ClientResponse> streamDownload(String projectId, String fileId) {
	  return Mono.zip(tokenService.getAccessToken(), resolveFileUrl(projectId, fileId))
	      .flatMap(tuple -> {
	        String token = tuple.getT1();
	        String url   = tuple.getT2();

	        return sdxWebClient.get()
	            .uri(URI.create(url))
	            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
	            .accept(MediaType.ALL)
	            .exchangeToMono(resp -> {
	              if (resp.statusCode().is2xxSuccessful()) return Mono.just(resp);
	              return resp.bodyToMono(String.class).defaultIfEmpty("")
	                  .flatMap(body -> Mono.error(new RemoteServiceException(
	                      "SDX " + resp.statusCode().value() + " al descargar: " + body,
	                      resp.rawStatusCode())));
	            });
	      })
	      .retryWhen(
	          Retry.backoff(2, Duration.ofMillis(400))
	              .filter(ex -> !(ex instanceof RemoteServiceException
	                && ((RemoteServiceException) ex).getStatus() >= 400
	                && ((RemoteServiceException) ex).getStatus() < 500))
	      );
	} 
}
