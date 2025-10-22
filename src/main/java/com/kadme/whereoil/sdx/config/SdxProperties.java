package com.kadme.whereoil.sdx.config;

import org.springframework.boot.context.properties.ConfigurationProperties;


/**
 * Propiedas para el servicio sdx
 * 
 * @author MarkoPortatil
 * @version 1.0.0
 * @since 13/08/2025
 */
@ConfigurationProperties(prefix = "sdx")
public record SdxProperties(
  String baseUrl,
  String filesRetrieveUrlTemplate,
  Timeouts timeouts
){
  public record Timeouts(Integer connectMs, Integer readMs){}
}
