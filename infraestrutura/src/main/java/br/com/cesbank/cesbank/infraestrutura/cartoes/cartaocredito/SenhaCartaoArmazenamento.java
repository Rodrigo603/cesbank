package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.time.Instant;
import java.util.Objects;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ISenhaCartao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

public final class SenhaCartaoArmazenamento implements ISenhaCartao {
    private final EntityManager entidades;
    private final PasswordEncoder senhas;
    private final TransactionTemplate tentativa;

    public SenhaCartaoArmazenamento(EntityManager entidades, PasswordEncoder senhas,
            PlatformTransactionManager transacoes) {
        this.entidades = entidades;
        this.senhas = senhas;
        this.tentativa = new TransactionTemplate(transacoes);
        tentativa.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public void definir(CartaoCreditoIdentificador cartao, String senha) {
        var referencia = entidades.getReference(CartaoCreditoJpa.class, cartao.toString());
        entidades.persist(new SenhaCartaoJpa(referencia, senhas.encode(senha)));
    }

    @Override
    public boolean confere(CartaoCreditoIdentificador cartao, String senha) {
        return Objects.requireNonNull(tentativa.execute(status -> {
            var credencial = entidades.find(SenhaCartaoJpa.class, cartao.toString(), LockModeType.PESSIMISTIC_WRITE);
            var agora = Instant.now();
            if (credencial == null || credencial.bloqueadaEm(agora)) {
                return false;
            }
            boolean confere = senhas.matches(senha, credencial.getHash());
            credencial.registrar(confere, agora);
            return confere;
        }));
    }
}
