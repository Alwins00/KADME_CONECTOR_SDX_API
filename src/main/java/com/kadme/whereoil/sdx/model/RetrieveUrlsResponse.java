package com.kadme.whereoil.sdx.model;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Reponse del servicio de SDA/files
 * 
 * @author MarkoPortatil
 * @version 1.0.0
 * @since 13/08/2025
 */
public record RetrieveUrlsResponse(
  @JsonProperty("@odata.context") String odataContext,
  List<FileValue> value
){
	/**
	 * Constructor
	 */
  public record FileValue(String Name, String URL, String ContentLength, String FileOBID, String ParentFileOBID){}
}
