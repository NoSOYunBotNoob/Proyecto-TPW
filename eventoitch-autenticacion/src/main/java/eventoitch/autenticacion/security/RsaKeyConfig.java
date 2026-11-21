package eventoitch.autenticacion.security;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.KeyUse;

@Configuration
public class RsaKeyConfig {

	@Value("${jwt.private-key-path}")
	private String privateKeyPath;
	@Value("${jwt.public-key-path}")
	private String publicKeyPath;
	@Value("${jwt.key-id}")
	private String keyId;

	@Bean
	RSAKey rsaKey() throws Exception {
		Path privatePath = Path.of(privateKeyPath);
		Path publicPath = Path.of(publicKeyPath);

		if (Files.exists(privatePath) != Files.exists(publicPath)) { throw new IllegalStateException("Falta una clave RSA; no se reemplazan claves existentes"); }
if (!Files.exists(privatePath)) {
			generarClaves(privatePath, publicPath);
		}

		RSAPrivateKey privateKey = leerClavePrivada(privatePath);
		RSAPublicKey publicKey = leerClavePublica(publicPath);
		return new RSAKey.Builder(publicKey)
				.privateKey(privateKey)
				.keyID(keyId)
				.keyUse(KeyUse.SIGNATURE)
				.algorithm(JWSAlgorithm.RS256)
				.build();
	}

	private void generarClaves(Path privatePath, Path publicPath) throws Exception {
		Files.createDirectories(privatePath.toAbsolutePath().getParent());
		Files.createDirectories(publicPath.toAbsolutePath().getParent());

		KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
		generator.initialize(2048);
		KeyPair keyPair = generator.generateKeyPair();

		escribirPem(privatePath, "PRIVATE KEY",
				keyPair.getPrivate().getEncoded());
		escribirPem(publicPath, "PUBLIC KEY",
				keyPair.getPublic().getEncoded());
	}

	private RSAPrivateKey leerClavePrivada(Path path) throws Exception {
		byte[] contenido = decodificarPem(Files.readString(path));
		return (RSAPrivateKey) KeyFactory.getInstance("RSA")
				.generatePrivate(new PKCS8EncodedKeySpec(contenido));
	}

	private RSAPublicKey leerClavePublica(Path path) throws Exception {
		byte[] contenido = decodificarPem(Files.readString(path));
		return (RSAPublicKey) KeyFactory.getInstance("RSA")
				.generatePublic(new X509EncodedKeySpec(contenido));
	}

	private byte[] decodificarPem(String pem) {
		String contenido = pem
				.replaceAll("-----BEGIN [A-Z ]+-----", "")
				.replaceAll("-----END [A-Z ]+-----", "")
				.replaceAll("\\s", "");
		return Base64.getDecoder().decode(contenido);
	}

	private void escribirPem(Path path, String tipo, byte[] contenido)
			throws Exception {
		String codificado = Base64.getMimeEncoder(64, new byte[] {'\n'})
				.encodeToString(contenido);
		String pem = "-----BEGIN " + tipo + "-----\n"
				+ codificado
				+ "\n-----END " + tipo + "-----\n";
		Files.writeString(path, pem, StandardCharsets.US_ASCII);
	}
}


