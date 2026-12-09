package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.limitesconta;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "LSF_CODIGO_SEGUNDO_FATOR")
public class CodigoSegundoFatorLimitesJpa {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "LSF_ID") private @Nullable Long identificador;
  @Column(name = "LSF_CLIENTE", columnDefinition = "text", nullable = false, updatable = false)
  private String cliente;
  @Column(name = "LSF_RESUMO", length = 64, nullable = false, updatable = false)
  private String resumo;
  @Column(name = "LSF_SAL", length = 32, nullable = false, updatable = false)
  private String sal;
  @Column(name = "LSF_EMITIDO_EM", nullable = false, updatable = false)
  private LocalDateTime emitidoEm;
  @Column(name = "LSF_EXPIRA_EM", nullable = false, updatable = false)
  private LocalDateTime expiraEm;
  @Column(name = "LSF_TENTATIVAS", nullable = false)
  private int tentativas;
  @Column(name = "LSF_ENCERRADO", nullable = false)
  private boolean encerrado;

  @SuppressWarnings("NullAway.Init") protected CodigoSegundoFatorLimitesJpa() {}

  CodigoSegundoFatorLimitesJpa(String cliente, String resumo, String sal, LocalDateTime emitidoEm,
      LocalDateTime expiraEm) {
    this.cliente = Objects.requireNonNull(cliente);
    this.resumo = Objects.requireNonNull(resumo);
    this.sal = Objects.requireNonNull(sal);
    this.emitidoEm = Objects.requireNonNull(emitidoEm);
    this.expiraEm = Objects.requireNonNull(expiraEm);
  }

  @Nullable Long getIdentificador() { return identificador; }
  String getCliente() { return cliente; }
  String getResumo() { return resumo; }
  String getSal() { return sal; }
  LocalDateTime getExpiraEm() { return expiraEm; }
  int getTentativas() { return tentativas; }
  boolean isEncerrado() { return encerrado; }

  void encerrar() { encerrado = true; }

  void registrarFalha(int maximo) {
    tentativas++;
    if (tentativas >= maximo) encerrado = true;
  }
}
