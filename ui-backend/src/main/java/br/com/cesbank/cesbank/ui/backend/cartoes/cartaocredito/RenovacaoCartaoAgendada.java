package br.com.cesbank.cesbank.ui.backend.cartoes.cartaocredito;

import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoAplicacaoServico;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

public final class RenovacaoCartaoAgendada {
    private static final Logger LOG = LoggerFactory.getLogger(RenovacaoCartaoAgendada.class);
    private final CartaoCreditoAplicacaoServico aplicacao;

    public RenovacaoCartaoAgendada(CartaoCreditoAplicacaoServico aplicacao) {
        this.aplicacao = aplicacao;
    }

    @Scheduled(cron = "${cesbank.cartao.renovacao-cron:0 15 3 * * *}", zone = "America/Fortaleza")
    public void renovarCartoes() {
        for (var id : aplicacao.listarParaRenovacao()) {
            try {
                aplicacao.renovar(id);
            } catch (RuntimeException erro) {
                LOG.error("Não foi possível processar a renovação do cartão {}.", id, erro);
            }
        }
    }
}
