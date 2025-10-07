package org.favour.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;

public class Album implements Serializable {
    private String name;
    private int tracks;
    private Integer length; // nullable

    // Add a no-arg constructor for Jackson deserialization
    public Album() {}

    @JsonCreator
    public Album(@JsonProperty("name") String name,
                 @JsonProperty("tracks") int tracks,
                 @JsonProperty("length") Integer length){
        if(name==null||name.isBlank()) throw new IllegalArgumentException("Album name cannot be empty.");
        if(tracks<=0)            throw new IllegalArgumentException("Album tracks must be > 0.");
        if(length!=null&&length<=0) throw new IllegalArgumentException("Album length must be > 0.");
        this.name=name.trim();
        this.tracks=tracks;
        this.length=length;
    }
    public String getName(){return name;}
    public int    getTracks(){return tracks;}
    public Integer getLength(){return length;}

    // Setters for Jackson (needed if not using @JsonCreator with all-args constructor)
    public void setName(String name) { this.name = name; }
    public void setTracks(int tracks) { this.tracks = tracks; }
    public void setLength(Integer length) { this.length = length; }


    @Override public String toString(){
        return name+" ("+tracks+" tracks, "+(length==null?"?":length)+" mins)";
    }
}