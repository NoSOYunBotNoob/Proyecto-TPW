package eventoitch.autenticacion.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import eventoitch.autenticacion.entity.Autenticacion;

@Service
public class JwtService {
	
	private final JwtEncoder jwtEncoder;
	@Value("${jwt.expiration}")
	private Long expiration;
	@Value("${jwt.service-expiration}")
	private Long serviceExpiration;
	@Value("${jwt.issuer}")
	private String issuer;
	@Value("${jwt.audience}")
	private String audience;
	@Value("${jwt.key-id}")
	private String keyId;
	
	public JwtService(JwtEncoder jwtEncoder) {
		this.jwtEncoder = jwtEncoder;
	}
	
	public String generarToken(Autenticacion autenticacion, List<String> roles) {
		Instant ahora = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(issuer)
				.issuedAt(ahora)
				.expiresAt(ahora.plus(expiration, ChronoUnit.SECONDS))
				.subject(autenticacion.getUsername())
				.audience(List.of(audience))
				.id(UUID.randomUUID().toString())
				.claim("usuarioId", autenticacion.getUsuarioId())
				.claim("roles", roles)
				.build();
		JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
				.keyId(keyId)
				.build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims))
				.getTokenValue();
	}
	
	public Instant calcularExpiracion() {
		return Instant.now().plus(expiration, ChronoUnit.SECONDS);
	}

	public String generarTokenServicio() {
		Instant ahora = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(issuer)
				.issuedAt(ahora)
				.expiresAt(ahora.plus(serviceExpiration, ChronoUnit.SECONDS))
				.subject("eventoitch-autenticacion")
				.audience(List.of(audience))
				.id(UUID.randomUUID().toString())
				.claim("tipo", "service")
				.claim("roles", List.of("SERVICE_AUTH"))
				.build();
		JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
				.keyId(keyId)
				.build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims))
				.getTokenValue();
	}
	
 public String generarTokenServicio(String id,String autoridad,long segundos) {
  Instant ahora=Instant.now();
  var claims=JwtClaimsSet.builder().issuer(issuer).issuedAt(ahora).expiresAt(ahora.plusSeconds(segundos))
   .subject(id).audience(List.of(audience)).id(UUID.randomUUID().toString()).claim("tipo","service")
   .claim("roles",List.of(autoridad)).build();
  return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).keyId(keyId).build(),claims)).getTokenValue();
 }}

