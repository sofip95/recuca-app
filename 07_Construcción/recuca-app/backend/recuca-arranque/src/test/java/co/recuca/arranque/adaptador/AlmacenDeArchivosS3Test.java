package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * DEC-210 · el adaptador del bucket cumple el mismo contrato que el local,
 * probado por HTTP contra un servidor que habla el protocolo S3 (S3Mock, de
 * Adobe), no contra un objeto simulado en memoria. MinIO retiró sus imágenes
 * públicas a finales de 2025; por eso no se usa aquí.
 */
@Testcontainers
@DisplayName("DEC-210 · archivos en el bucket S3")
class AlmacenDeArchivosS3Test {

    @Container
    static final GenericContainer<?> S3 = new GenericContainer<>("adobe/s3mock:3.12.0").withExposedPorts(9090);

    static final String BUCKET = "recuca-prueba";
    static AlmacenDeArchivosS3 almacen;

    @BeforeAll
    static void preparar() {
        try (S3Client admin = cliente()) {
            admin.createBucket(b -> b.bucket(BUCKET));
        }
        almacen = nuevo(BUCKET);
    }

    @AfterAll
    static void cerrar() {
        if (almacen != null) almacen.destroy();
    }

    @Test
    @DisplayName("guarda y lee los mismos bytes, con ruta propia, tamaño y huella")
    void guardaYLee() {
        byte[] pdf = "%PDF-1.7 contrato".getBytes(StandardCharsets.UTF_8);

        ArchivoAlmacenado a = almacen.guardar("contratos", "Contrato de Ana.pdf", "PDF", pdf);

        assertThat(a.ruta()).matches("contratos/[0-9a-f-]{36}\\.pdf");
        assertThat(a.nombreOriginal()).isEqualTo("Contrato de Ana.pdf");
        assertThat(a.tamanoBytes()).isEqualTo(pdf.length);
        assertThat(a.hash()).isEqualTo(Huella.sha256(pdf)).hasSize(64);
        assertThat(almacen.leer(a.ruta())).isEqualTo(pdf);
    }

    @Test
    @DisplayName("dos archivos con el mismo nombre no se pisan")
    void mismoNombreNoSePisa() {
        ArchivoAlmacenado uno = almacen.guardar("documental", "cedula.pdf", "PDF", new byte[]{1});
        ArchivoAlmacenado dos = almacen.guardar("documental", "cedula.pdf", "PDF", new byte[]{2});

        assertThat(uno.ruta()).isNotEqualTo(dos.ruta());
        assertThat(almacen.leer(uno.ruta())).containsExactly(1);
        assertThat(almacen.leer(dos.ruta())).containsExactly(2);
    }

    @Test
    @DisplayName("un archivo que no existe y una ruta que intenta salir se rechazan")
    void rutasInvalidas() {
        assertThatThrownBy(() -> almacen.leer("documental/no-existe.pdf")).isInstanceOf(UncheckedIOException.class);
        assertThatThrownBy(() -> almacen.leer("../otro/archivo.pdf")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> almacen.leer("/documental/a.pdf")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("no arranca si el bucket no existe o falta una variable")
    void noArrancaMalConfigurado() {
        assertThatThrownBy(() -> nuevo("bucket-que-no-existe"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("bucket-que-no-existe");
        assertThatThrownBy(() -> new AlmacenDeArchivosS3(BUCKET, url(), "us-east-1", "", "x", true))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("RECUCA_S3_CLAVE_DE_ACCESO");
    }

    private static AlmacenDeArchivosS3 nuevo(String bucket) {
        return new AlmacenDeArchivosS3(bucket, url(), "us-east-1", "prueba",
                "prueba", true);
    }

    private static String url() {
        return "http://" + S3.getHost() + ":" + S3.getMappedPort(9090);
    }

    private static S3Client cliente() {
        return S3Client.builder()
                .endpointOverride(URI.create(url()))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create("prueba", "prueba")))
                .forcePathStyle(true)
                .build();
    }
}
