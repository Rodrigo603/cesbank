package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.arquivogerado;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "AQR_ARQUIVO_GERADO")
public class ArquivoGeradoJpa implements IAgregadoJpa<ArquivoGerado> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "AQR_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "AQR_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Size(max = 10)
  @Column(name = "AQR_FORMATO")
  private String formato;

  @Column(name = "AQR_CONTEUDO", columnDefinition = "bytea")
  private byte @Nullable [] conteudo;

  @SuppressWarnings("NullAway.Init")
  protected ArquivoGeradoJpa() {}

  public ArquivoGeradoJpa(
      @Nullable Long identificador, String formato, byte @Nullable [] conteudo) {
    this.identificador = identificador;
    this.formato = formato;
    this.conteudo = conteudo == null ? null : conteudo.clone();
  }

  public static ArquivoGeradoJpa de(ArquivoGerado a) {
    return new ArquivoGeradoJpa(
        a.getIdentificador().map(i -> Long.valueOf(i.toString())).orElse(null),
        a.getFormato().name(),
        a.isDescartado() ? null : a.copiarConteudo());
  }

  public ArquivoGerado paraDominio() {
    return new ArquivoGerado(
        Optional.ofNullable(identificador).map(i -> new ArquivoGeradoIdentificador(i.toString())),
        FormatoArquivo.valueOf(formato),
        Optional.ofNullable(conteudo));
  }

  public @Nullable Long getIdentificador() {
    return identificador;
  }

  public @Nullable Long getVersao() {
    return versao;
  }

  public void definirVersao(@Nullable Long versao) {
    this.versao = versao;
  }
}
