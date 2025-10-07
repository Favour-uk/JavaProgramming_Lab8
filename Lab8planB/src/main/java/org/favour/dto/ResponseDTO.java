package org.favour.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.Serializable; // <--- IMPORT THIS

public class ResponseDTO implements Serializable { // <--- IMPLEMENT THIS INTERFACE
    private static final long serialVersionUID = 1L; // <--- ADD THIS SERIAL VERSION UID (highly recommended)

    public final boolean success;
    public final Object  payload;

    @JsonCreator
    public ResponseDTO(@JsonProperty("success") boolean success,
                       @JsonProperty("payload") Object payload){
        this.success = success;
        this.payload = payload;
    }
}