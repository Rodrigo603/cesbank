package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.util.Objects;
import java.util.function.Supplier;

import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.spi.ITransacaoCartao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IPerfilCartaoConsulta;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IFaturaCartaoConsulta;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ISenhaCartao;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi.ICompraCartaoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.spi.IFaturaRepositorio;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration(proxyBeanMethods = false)
public class CartaoInfraestruturaConfiguracao {
    @Bean
    IFaturaCartaoConsulta faturaCartaoConsulta(IFaturaRepositorio faturas, ICompraCartaoRepositorio compras,
            IRelogio relogio) {
        return new PosicaoFaturaCartaoConsulta(faturas, compras, relogio);
    }

    @Bean
    IPerfilCartaoConsulta perfilCartaoConsulta(EntityManager entidades, IClienteRepositorio clientes) {
        return new PerfilCartaoConsulta(entidades, clientes);
    }

    @Bean
    ISenhaCartao senhaCartao(EntityManager entidades, PasswordEncoder senhas, PlatformTransactionManager transacoes) {
        return new SenhaCartaoArmazenamento(entidades, senhas, transacoes);
    }

    @Bean
    ITransacaoCartao transacaoCartao(PlatformTransactionManager gerenciador) {
        var transacao = new TransactionTemplate(gerenciador);
        return new ITransacaoCartao() {
            @Override
            public <T> T executar(Supplier<T> operacao) {
                return Objects.requireNonNull(transacao.execute(estado -> operacao.get()));
            }
        };
    }
}
