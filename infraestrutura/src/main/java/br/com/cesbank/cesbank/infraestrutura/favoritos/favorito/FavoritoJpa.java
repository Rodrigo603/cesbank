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
  @Column(name = "FAV_CLIENTE", columnDefinition = "text")
  private String cliente;

  @NotNull
  @Size(max = Favorito.TAMANHO_APELIDO)
  @Column(name = "FAV_APELIDO")
  private String apelido;

  @NotNull
  @Size(max = 20)
  @Column(name = "FAV_TIPO")
  private String tipo;

  @Size(max = 20)
  @Column(name = "FAV_TIPO_CHAVE")
  private @Nullable String tipoChave;

  @Size(max = 500)
  @Column(name = "FAV_CHAVE")
  private @Nullable String chave;

  @Size(max = 500)
  @Column(name = "FAV_INSTITUICAO")
  private @Nullable String instituicao;

  @Size(max = 500)
  @Column(name = "FAV_AGENCIA")
  private @Nullable String agencia;

  @Size(max = 500)
  @Column(name = "FAV_CONTA")
  private @Nullable String conta;

  @Size(max = 500)
  @Column(name = "FAV_DOCUMENTO")
  private @Nullable String documento;

  @NotNull
  @Size(max = 500)
  @Column(name = "FAV_DESTINO")
  private String destino;

  @Column(name = "FAV_TITULAR", columnDefinition = "text")
  private @Nullable String titular;

  @NotNull
  @Column(name = "FAV_VALIDADO_EM")
  private Instant validadoEm;

  @Column(name = "FAV_INVALIDO", nullable = false)
  private boolean invalido;

  @Column(name = "FAV_REMOVIDO", nullable = false)
  private boolean removido;

  @Size(max = Favorito.TAMANHO_APELIDO)
  @Column(name = "FAV_APELIDO_ATIVO")
  private @Nullable String apelidoAtivo;

  @Size(max = 500)
  @Column(name = "FAV_DESTINO_ATIVO")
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
