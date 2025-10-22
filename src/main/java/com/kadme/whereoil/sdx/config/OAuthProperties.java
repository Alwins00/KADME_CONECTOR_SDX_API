package com.kadme.whereoil.sdx.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades de autenticacion
 * 
 * @author MarkoPortatil
 * @version 1.0.0
 * @since 13/08/2025 
 */
@ConfigurationProperties(prefix = "oauth")
public record OAuthProperties(
  String tokenUrl,
  String clientId,
  String clientSecret,
  String username,
  String password,
  String scope,
  String grantType
){}
