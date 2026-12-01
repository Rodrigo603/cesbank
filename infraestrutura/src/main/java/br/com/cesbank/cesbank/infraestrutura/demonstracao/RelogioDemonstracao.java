package br.com.cesbank.cesbank.infraestrutura.demonstracao;

import java.time.LocalDateTime;
import java.util.Objects;

import org.apache.commons.lang3.Validate;
import org.springframework.stereotype.Component;

import br.com.cesbank.cesbank.aplicacao.demonstracao.spi.IRelogioDemonstracao;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

/**
 * Relógio de negócio da aplicação: a hora real no fuso do Cesbank mais os dias avançados na
 * demonstração. O avanço fica gravado no banco e só anda para a frente, porque faturas já fechadas não
 * podem voltar a ficar abertas, nem quando o backend reinicia. Ele é lido do banco a cada consulta, sem
 * cópia em memória: se a transação do avanço for desfeita, o relógio volta junto.
 */
@Component
public class RelogioDemonstracao implements IRelogio, IRelogioDemonstracao {
	public static final long DIAS_MAXIMOS_POR_AVANCO = 400;

	private final IRelogioDemonstracaoRepositorioJpa repositorioJpa;

	public RelogioDemonstracao(IRelogioDemonstracaoRepositorioJpa repositorioJpa) {
		this.repositorioJpa = Objects.requireNonNull(repositorioJpa);
	}

	@Override
	public LocalDateTime agora() {
		return LocalDateTime.now(FUSO_HORARIO).plusDays(getDiasAvancados());
	}

	@Override
	public long getDiasAvancados() {
		return repositorioJpa.findById(RelogioDemonstracaoJpa.LINHA_UNICA)
				.map(RelogioDemonstracaoJpa::getDiasAvancados).orElse(0L);
	}

	@Override
	public synchronized void avancarDias(long dias) {
		Validate.isTrue(dias > 0 && dias <= DIAS_MAXIMOS_POR_AVANCO, "Avance entre 1 e %s dias",
				DIAS_MAXIMOS_POR_AVANCO);
		repositorioJpa.save(new RelogioDemonstracaoJpa(getDiasAvancados() + dias));
	}
}
