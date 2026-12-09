package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.io.UncheckedIOException;
import java.net.URI;
import java.util.UUID;

/**
 * Adaptador de producción del puerto {@link AlmacenDeArchivos}: el bucket S3
 * de Railway (DEC-042, DEC-210).
 *
 * <p>Cumple el mismo contrato que {@link AlmacenDeArchivosLocal}: la ruta es la
 * carpeta del contexto más un UUID y la extensión, nunca el nombre que la
 * persona escribió; el tamaño y la huella SHA-256 salen de los bytes reales.
 * La ruta guardada en la base es la clave del objeto en el bucket, así que un
 * archivo se encuentra igual con cualquiera de los dos adaptadores.</p>
 *
 * <p>No hay borrar ni listar (RN-19), igual que en el puerto.</p>
 *
 * <p><b>Sin valores por omisión.</b> Con {@code RECUCA_ALMACENAMIENTO_TIPO=s3},
 * si falta el bucket, el punto de acceso o una credencial, el arranque falla:
 * un sistema que «guarda» archivos sin poder hacerlo es peor que uno que no
 * arranca. Al arrancar comprueba además que el bucket existe y que las
 * credenciales lo alcanzan.</p>
 */
@Component
@ConditionalOnProperty(name = "recuca.almacenamiento.tipo", havingValue = "s3")
public class AlmacenDeArchivosS3 implements AlmacenDeArchivos, DisposableBean {

    private final S3Client cliente;
    private final String bucket;

    @Autowired
    public AlmacenDeArchivosS3(@Value("${recuca.almacenamiento.s3.bucket}") String bucket,
                               @Value("${recuca.almacenamiento.s3.punto-de-acceso}") String puntoDeAcceso,
                               @Value("${recuca.almacenamiento.s3.region}") String region,
                               @Value("${recuca.almacenamiento.s3.clave-de-acceso}") String claveDeAcceso,
                               @Value("${recuca.almacenamiento.s3.clave-secreta}") String claveSecreta,
                               @Value("${recuca.almacenamiento.s3.estilo-de-ruta:false}") boolean estiloDeRuta) {
        this(S3Client.builder()
                .endpointOverride(URI.create(exigir(puntoDeAcceso, "RECUCA_S3_PUNTO_DE_ACCESO")))
                .region(Region.of(exigir(region, "RECUCA_S3_REGION")))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(
                        exigir(claveDeAcceso, "RECUCA_S3_CLAVE_DE_ACCESO"),
                        exigir(claveSecreta, "RECUCA_S3_CLAVE_SECRETA"))))
                .forcePathStyle(estiloDeRuta)
                .build(), exigir(bucket, "RECUCA_S3_BUCKET"));
    }

    AlmacenDeArchivosS3(S3Client cliente, String bucket) {
        this.cliente = cliente;
        this.bucket = bucket;
        try {
            cliente.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
        } catch (SdkException e) {
            throw new IllegalStateException("No se pudo alcanzar el bucket «" + bucket
                    + "» (revise RECUCA_S3_*): " + e.getMessage(), e);
        }
    }

    @Override
    public ArchivoAlmacenado guardar(String carpeta, String nombreOriginal, String formato, byte[] contenido) {
        String hash = Huella.sha256(contenido);
        String ruta = carpeta + "/" + UUID.randomUUID() + "." + formato.toLowerCase();
        try {
            // CU-021 FE-04: si el bucket falla, se lanza antes de que el caso de
            // uso llegue a insertar la referencia en la base.
            cliente.putObject(b -> b.bucket(bucket).key(ruta).contentLength((long) contenido.length),
                    RequestBody.fromBytes(contenido));
        } catch (SdkException e) {
            throw new UncheckedIOException("No se pudo guardar el archivo " + ruta + " en el bucket",
                    new java.io.IOException(e.getMessage(), e));
        }
        return new ArchivoAlmacenado(ruta, nombreOriginal, formato, contenido.length, hash);
    }

    @Override
    public byte[] leer(String ruta) {
        if (ruta == null || ruta.isBlank() || ruta.startsWith("/") || ruta.contains("..")) {
            throw new IllegalArgumentException("Ruta de archivo fuera del almacenamiento: " + ruta);
        }
        try {
            return cliente.getObjectAsBytes(b -> b.bucket(bucket).key(ruta)).asByteArray();
        } catch (NoSuchKeyException e) {
            throw new UncheckedIOException("No existe el archivo " + ruta,
                    new java.io.FileNotFoundException(ruta));
        } catch (SdkException e) {
            throw new UncheckedIOException("No se pudo leer el archivo " + ruta + " del bucket",
                    new java.io.IOException(e.getMessage(), e));
        }
    }

    @Override
    public void destroy() {
        cliente.close();
    }

    private static String exigir(String valor, String variable) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException("Falta " + variable + " (almacenamiento en S3, DEC-210)");
        }
        return valor.strip();
    }
}
