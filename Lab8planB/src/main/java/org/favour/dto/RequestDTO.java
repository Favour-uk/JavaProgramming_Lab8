package org.favour.dto;

import org.favour.model.MusicBand;
import java.io.Serializable;

public class RequestDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    public String    command;
    public String[]  args;
    public String    login, password;
    public MusicBand musicBand;
    public Long      id; // <--- CHANGE THIS FROM Integer TO Long

    // No-arg constructor for Jackson deserialization
    public RequestDTO() {}

    // Getters for convenience
    public String getCommand() {
        return command;
    }

    public String[] getArgs() {
        return args;
    }

    public String getLogin() {
        return login;
    }

    public String getPassword() {
        return password;
    }

    public MusicBand getMusicBand() {
        return musicBand;
    }

    public Long getId() { // <--- CHANGE THIS RETURN TYPE TO Long
        return id;
    }
}