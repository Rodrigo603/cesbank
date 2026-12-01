package br.com.cesbank.cesbank.ui.backend.demonstracao;

import java.time.LocalDateTime;
import java.util.Objects;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.cesbank.cesbank.aplicacao.demonstracao.spi.IRelogioDemonstracao;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaServico;

import dev.sauloaraujo.d5.framework.ui.Backend;

/**
 * Relógio da demonstração, como o do protótipo: avança dias para mostrar prazos e vencimentos. A cada
 * avanço roda a rotina de fechamento das faturas, como aconteceria com a passagem real dos dias.
 */
@RestController
@RequestMapping(Backend.PREFIXO + "demonstracao/relogio")
public class RelogioControlador {
	private final IRelogioDemonstracao relogio;
	private final FaturaServico faturaServico;

	public RelogioControlador(IRelogioDemonstracao relogio, FaturaServico faturaServico) {
		this.relogio = Objects.requireNonNull(relogio);
		this.faturaServico = Objects.requireNonNull(faturaServico);
	}

	@GetMapping
	public RelogioRecurso consultar() {
		return new RelogioRecurso(relogio.agora(), relogio.getDiasAvancados());
	}

	@PostMapping("avancar")
	public RelogioRecurso avancar(@RequestBody AvancoRequisicao requisicao) {
		Objects.requireNonNull(requisicao);
		relogio.avancarDias(requisicao.dias());
		faturaServico.atualizarFaturas();
		return consultar();
	}

	public record RelogioRecurso(LocalDateTime agora, long diasAvancados) {
	}

	public record AvancoRequisicao(long dias) {
	}
}
