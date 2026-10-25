package ar.edu.utn.frba.dds.logistica.storage;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import java.io.IOException;
import java.io.InputStream;

public class MinioAlmacenFotos implements AlmacenFotos {
    private final MinioClient client;
    private final String bucket;

    public MinioAlmacenFotos(String endpoint, String accessKey, String secretKey, String bucket) {
        client = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
        this.bucket = bucket;
    }

    @Override public void guardar(String key, InputStream contenido, long tamanio, String contentType) throws IOException {
        try {
            asegurarBucket();
            client.putObject(PutObjectArgs.builder().bucket(bucket).object(key).stream(contenido, tamanio, -1)
                    .contentType(contentType).build());
        } catch (Exception e) { throw new IOException("No se pudo guardar la foto", e); }
    }

    @Override public InputStream descargar(String key) throws IOException {
        try { return client.getObject(GetObjectArgs.builder().bucket(bucket).object(key).build()); }
        catch (Exception e) { throw new IOException("No se pudo recuperar la foto", e); }
    }

    @Override public void eliminar(String key) throws IOException {
        try { client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build()); }
        catch (Exception e) { throw new IOException("No se pudo eliminar la foto", e); }
    }

    private void asegurarBucket() throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }
}
