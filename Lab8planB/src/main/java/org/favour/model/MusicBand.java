package org.favour.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.ZonedDateTime;
import java.util.Objects;

public class MusicBand implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private Coordinates coordinates;
    private ZonedDateTime creationDate;
    private Long numberOfParticipants;
    private Long singlesCount;
    private MusicGenre genre;
    private Album bestAlbum;
    private transient StringProperty owner;
    private transient boolean newOrUpdated = false;

    // Default constructor (important for deserialization)
    public MusicBand() {
        this.owner = new SimpleStringProperty();
    }

    // Full constructor (existing one)
    public MusicBand(Long id, String name, Coordinates coordinates, ZonedDateTime creationDate,
                     Long numberOfParticipants, Long singlesCount, MusicGenre genre, Album bestAlbum, String owner) {
        this.id = id;
        this.name = name;
        this.coordinates = coordinates;
        this.creationDate = creationDate;
        this.numberOfParticipants = numberOfParticipants;
        this.singlesCount = singlesCount;
        this.genre = genre;
        this.bestAlbum = bestAlbum;
        this.owner = new SimpleStringProperty(owner);
    }

    // NEW CONVENIENCE CONSTRUCTOR TO MATCH THE PROBLEMATIC CALL
    public MusicBand(String name, Coordinates coordinates, int numberOfParticipants, int singlesCount,
                     MusicGenre genre, Album bestAlbum, String owner) {
        // Delegate to the full constructor
        // Pass null for id and creationDate (server will assign)
        // Cast int parameters to Long
        this(null, name, coordinates, null,
                (long) numberOfParticipants, (long) singlesCount, // Cast int to Long
                genre, bestAlbum, owner);
    }

    // --- Getters and Setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Coordinates getCoordinates() {
        return coordinates;
    }

    public void setCoordinates(Coordinates coordinates) {
        this.coordinates = coordinates;
    }

    public ZonedDateTime getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(ZonedDateTime creationDate) {
        this.creationDate = creationDate;
    }

    public Long getNumberOfParticipants() {
        return numberOfParticipants;
    }

    public void setNumberOfParticipants(Long numberOfParticipants) {
        this.numberOfParticipants = numberOfParticipants;
    }

    public Long getSinglesCount() {
        return singlesCount;
    }

    public void setSinglesCount(Long singlesCount) {
        this.singlesCount = singlesCount;
    }

    public MusicGenre getGenre() {
        return genre;
    }

    public void setGenre(MusicGenre genre) {
        this.genre = genre;
    }

    public Album getBestAlbum() {
        return bestAlbum;
    }

    public void setBestAlbum(Album bestAlbum) {
        this.bestAlbum = bestAlbum;
    }

    public String getOwner() {
        return owner.get();
    }

    public void setOwner(String owner) {
        this.owner.set(owner);
    }

    public StringProperty ownerProperty() {
        return owner;
    }

    public boolean isNewOrUpdated() {
        return newOrUpdated;
    }

    public void setNewOrUpdated(boolean newOrUpdated) {
        this.newOrUpdated = newOrUpdated;
    }


    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MusicBand musicBand = (MusicBand) o;
        return Objects.equals(id, musicBand.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "MusicBand{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", coordinates=" + coordinates +
                ", creationDate=" + creationDate +
                ", numberOfParticipants=" + numberOfParticipants +
                ", singlesCount=" + singlesCount +
                ", genre=" + genre +
                ", bestAlbum=" + bestAlbum +
                ", owner='" + getOwner() + '\'' +
                ", newOrUpdated=" + newOrUpdated +
                '}';
    }

    // Custom serialization for transient properties
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        this.owner = new SimpleStringProperty((String) in.readObject());
    }

    private void writeObject(ObjectOutputStream out) throws IOException {
        out.defaultWriteObject();
        out.writeObject(owner.get());
    }
}