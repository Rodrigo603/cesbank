package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaovirtual;


import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtual;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.CartaoCreditoJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "CAV_CARTAO_VIRTUAL", indexes = @Index(columnList = "CAR_ID"))
public class CartaoVirtualJpa implements IAgregadoJpa<CartaoVirtual> {
    @Id @Column(updatable = false) @Size(max = CartaoVirtualIdentificador.TAMANHO)
    private String identificador;
    @NotNull @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "CAR_ID", updatable = false)
    private CartaoCreditoJpa cartao;
    @NotNull @Size(max = 19) @Column(unique = true, updatable = false) private String numero;
    private boolean descartado;

    public CartaoVirtualJpa(CartaoVirtual dominio, CartaoCreditoJpa cartao) {
        identificador = dominio.getIdentificador().orElseThrow().toString();
        this.cartao = cartao;
        numero = dominio.getNumero();
        descartado = dominio.isDescartado();
    }

    public CartaoVirtual paraDominio() {
        return new CartaoVirtual(new CartaoVirtualIdentificador(identificador),
                new CartaoCreditoIdentificador(cartao.getIdentificador()), numero, descartado);
    }

    @SuppressWarnings("NullAway.Init")
    protected CartaoVirtualJpa() {}

    public String getIdentificador() { return identificador; }
}
