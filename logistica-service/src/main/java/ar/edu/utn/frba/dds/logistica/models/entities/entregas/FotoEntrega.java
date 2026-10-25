package ar.edu.utn.frba.dds.logistica.models.entities.entregas;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDateTime;

/** Metadata persisted with the delivery; file bytes live in object storage. */
public class FotoEntrega {
    private String id;
    private String storageKey;
    private String contentType;
    private long tamanioBytes;
    private LocalDateTime cargadaEn;
    private boolean publicada;

    public FotoEntrega() { }
    public FotoEntrega(String id, String storageKey, String contentType, long tamanioBytes) {
        this.id = id; this.storageKey = storageKey; this.contentType = contentType;
        this.tamanioBytes = tamanioBytes; this.cargadaEn = LocalDateTime.now();
    }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    @JsonIgnore public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public long getTamanioBytes() { return tamanioBytes; }
    public void setTamanioBytes(long tamanioBytes) { this.tamanioBytes = tamanioBytes; }
    public LocalDateTime getCargadaEn() { return cargadaEn; }
    public void setCargadaEn(LocalDateTime cargadaEn) { this.cargadaEn = cargadaEn; }
    public boolean isPublicada() { return publicada; }
    public void setPublicada(boolean publicada) { this.publicada = publicada; }
}
