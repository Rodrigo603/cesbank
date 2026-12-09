package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import jakarta.persistence.*;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "CPX_CODIGO_CONFIRMACAO")
public class CodigoConfirmacaoChavePixJpa {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "CPX_ID") private @Nullable Long id;
  @Column(name = "CPX_DESAFIO", nullable = false, unique = true) private String desafio;
  @Column(name = "CPX_RESUMO", nullable = false, length = 64) private String resumo;
  @Column(name = "CPX_SAL", nullable = false, length = 32) private String sal;
  @Column(name = "CPX_CONTATO", nullable = false, length = 500) private String contato;
  @Column(name = "CPX_EMITIDO_EM", nullable = false) private Instant emitidoEm;
  @Column(name = "CPX_EXPIRA_EM", nullable = false) private Instant expiraEm;
  @Column(name = "CPX_TENTATIVAS", nullable = false) private int tentativas;
  @Column(name = "CPX_ENCERRADO", nullable = false) private boolean encerrado;

  @SuppressWarnings("NullAway.Init") protected CodigoConfirmacaoChavePixJpa() {}

  CodigoConfirmacaoChavePixJpa(String desafio, String resumo, String sal, String contato, Instant emitidoEm, Instant expiraEm) {
    this.desafio = desafio;
    this.resumo = resumo;
    this.sal = sal;
    this.contato = contato;
    this.emitidoEm = emitidoEm;
    this.expiraEm = expiraEm;
  }

  String getDesafio() { return desafio; }
  String getContato() { return contato; }
  String getResumo() { return resumo; }
  String getSal() { return sal; }
  Instant getExpiraEm() { return expiraEm; }
  boolean isEncerrado() { return encerrado; }
  void encerrar() { encerrado = true; }
  void falhar() { if (++tentativas >= 5) encerrado = true; }
}
