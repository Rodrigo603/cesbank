package br.com.cesbank.cesbank.infraestrutura.favoritos.favorito;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(
    name = "FAV_FAVORITO",
    uniqueConstraints = {
      @UniqueConstraint(columnNames = {"FAV_CLIENTE", "FAV_APELIDO_ATIVO"}),
      @UniqueConstraint(columnNames = {"FAV_CLIENTE", "FAV_DESTINO_ATIVO"})
    })
public class FavoritoJpa implements IAgregadoJpa<Favorito> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "FAV_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "FAV_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Column(name = "FAV_CLIENTE", columnDefinition = "text", nullable = false)
  private String cliente;

  @NotNull
  @Size(max = Favorito.TAMANHO_APELIDO)
  @Column(name = "FAV_APELIDO", length = 100, nullable = false)
  private String apelido;

  @NotNull
  @Column(name = "FAV_TIPO", length = 20, nullable = false)
  private String tipo;

  @Column(name = "FAV_TIPO_CHAVE", length = 20)
  private @Nullable String tipoChave;

  @Column(name = "FAV_CHAVE", length = 500)
  private @Nullable String chave;

  @Column(name = "FAV_INSTITUICAO", length = 500)
  private @Nullable String instituicao;

  @Column(name = "FAV_AGENCIA", length = 500)
  private @Nullable String agencia;

  @Column(name = "FAV_CONTA", length = 500)
  private @Nullable String conta;

  @Column(name = "FAV_DOCUMENTO", length = 500)
  private @Nullable String documento;

  @NotNull
  @Column(name = "FAV_DESTINO", length = 500, nullable = false)
  private String destino;

  @Column(name = "FAV_TITULAR", columnDefinition = "text")
  private @Nullable String titular;

  @NotNull
  @Column(name = "FAV_VALIDADO_EM", nullable = false)
  private Instant validadoEm;

  @Column(name = "FAV_INVALIDO", nullable = false)
  private boolean invalido;

  @Column(name = "FAV_REMOVIDO", nullable = false)
  private boolean removido;

  @Column(name = "FAV_APELIDO_ATIVO", length = 100)
  private @Nullable String apelidoAtivo;

  @Column(name = "FAV_DESTINO_ATIVO", length = 500)
  private @Nullable String destinoAtivo;

  @SuppressWarnings("NullAway.Init")
  protected FavoritoJpa() {}

  public static FavoritoJpa de(Favorito f) {
    Objects.requireNonNull(f);
    var j = new FavoritoJpa();
    var d = f.getDestino().destino();
    j.identificador = f.getIdentificador().map(i -> Long.valueOf(i.toString())).orElse(null);
    j.cliente = f.getCliente();
    j.apelido = f.getApelido();
    j.tipo = d.tipo().name();
    j.tipoChave = d.tipoChave().orElse(null);
    j.chave = d.chave().orElse(null);
    j.instituicao = d.instituicao().orElse(null);
    j.agencia = d.agencia().orElse(null);
    j.conta = d.conta().orElse(null);
    j.documento = d.documento().orElse(null);
    j.destino = f.getDestino().identificadorDestino();
    j.titular = f.getDestino().nomeTitular().orElse(null);
    j.validadoEm = f.getValidadoEm();
    j.invalido = f.isInvalido();
    j.removido = f.isRemovido();
    j.apelidoAtivo = f.isRemovido() ? null : Favorito.normalizarApelido(f.getApelido());
    j.destinoAtivo = f.isRemovido() ? null : f.getDestino().identificadorDestino();
    return j;
  }

  public Favorito paraDominio() {
    var d =
        new DestinoFavorito(
            TipoDestinoFavorito.valueOf(tipo),
            Optional.ofNullable(tipoChave),
            Optional.ofNullable(chave),
            Optional.ofNullable(instituicao),
            Optional.ofNullable(agencia),
            Optional.ofNullable(conta),
            Optional.ofNullable(documento));
    return new Favorito(
        Optional.ofNullable(identificador).map(i -> new FavoritoIdentificador(i.toString())),
        cliente,
        apelido,
        new DestinoValidado(d, destino, Optional.ofNullable(titular)),
        validadoEm,
        invalido,
        removido);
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
