import { useState } from 'react';
import { formatarValor } from '../../operacoesbancarias/transferencia/transferencia.api';
import { queryOptions, useSuspenseQuery, useMutation } from '@tanstack/react-query';
import { chamarApi, clienteConsultas, mensagemErro } from '../../../d5';
import { possuiOperacaoConjunta, retomarOperacaoConjunta } from '../../../d5/api';
import estilos from './abertura-conta.module.css';
interface Convite {
  identificador: string;
  subtipo: string;
  situacao: string;
  nomeSolicitante: string;
  titulares: string[];
  aceites: string[];
  versaoTermos: string;
  versaoPrivacidade: string;
  conta?: string;
  descricaoConta?: string;
}
interface Debito {
  identificador: string;
  conta: string;
  descricaoConta: string;
  referencia: string;
  valor: string;
  moeda: string;
  caminho: string;
  titulares: string[];
  aprovacoes: Record<string, string>;
  consumida: boolean;
}
interface Dados {
  cliente: string;
  convites: Convite[];
  debitos: Debito[];
  informacoes: { termosUso: string; privacidade: string };
}
const api = '/backend/cadastro/conta-conjunta';
const consulta = queryOptions({
  queryKey: ['F5', 'conjuntas'],
  queryFn: () => chamarApi<Dados>(api + '/pesquisa'),
  retry: false,
});
export function loader() {
  return clienteConsultas.ensureQueryData(consulta);
}
export function ContasConjuntas() {
  const { data: dados, refetch } = useSuspenseQuery(consulta);
  const [consentimentos, setConsentimentos] = useState<Record<string, boolean>>({});
  const [sucesso, setSucesso] = useState('');
  const acao = useMutation({
    mutationFn: async ({ caminho, corpo }: { caminho: string; corpo?: unknown }) =>
      chamarApi(api + caminho, { method: 'POST', corpo }),
    onSuccess: async () => {
      setSucesso('Aprovação registrada.');
      await refetch();
    },
  });
  const retomar = useMutation({
    mutationFn: retomarOperacaoConjunta,
    onSuccess: async () => {
      setSucesso('Operação executada. Consulte o resultado na tela de origem.');
      await refetch();
    },
  });
  return (
    <main className={estilos['tela']}>
      <h1>Contas conjuntas</h1>
      <p>
        Na conta simples, cada débito aguarda todos os titulares. Na solidária, qualquer titular
        pode movimentar.
      </p>
      <button type="button" onClick={() => refetch()}>
        Atualizar
      </button>
      {sucesso && <p role="status">{sucesso}</p>}
      {(acao.isError || retomar.isError) && (
        <p role="alert">{mensagemErro(acao.error ?? retomar.error)}</p>
      )}
      <h2>Aberturas e aceites</h2>
      {dados.convites.length === 0 && <p>Nenhum convite de abertura.</p>}
      {dados.convites.map((c) => (
        <section className={estilos['cartao']} key={c.identificador}>
          <h3>
            {c.nomeSolicitante} ·{' '}
            {c.subtipo === 'CONJUNTA_SIMPLES' ? 'Conjunta simples' : 'Conjunta solidária'}
          </h3>
          <p>
            {c.aceites.length} de {c.titulares.length} aceites.{' '}
            {c.conta ? `Conta criada: ${c.descricaoConta}` : 'Aguardando todos os titulares.'}
          </p>
          {!c.aceites.includes(dados.cliente) && (
            <>
              <details>
                <summary>Termos de uso · versão {c.versaoTermos}</summary>
                <p style={{ whiteSpace: 'pre-wrap' }}>{dados.informacoes.termosUso}</p>
              </details>
              <details>
                <summary>Privacidade · versão {c.versaoPrivacidade}</summary>
                <p style={{ whiteSpace: 'pre-wrap' }}>{dados.informacoes.privacidade}</p>
              </details>
              <label>
                <input
                  type="checkbox"
                  checked={Boolean(consentimentos[c.identificador])}
                  onChange={(e) =>
                    setConsentimentos({ ...consentimentos, [c.identificador]: e.target.checked })
                  }
                />{' '}
                Aceito os termos, a privacidade e a cotitularidade desta conta.
              </label>
              <button
                disabled={!consentimentos[c.identificador] || acao.isPending}
                onClick={() =>
                  acao.mutate({
                    caminho: `/${c.identificador}/aceitar`,
                    corpo: {
                      aceitouTermos: true,
                      aceitouPrivacidade: true,
                      versaoTermos: c.versaoTermos,
                      versaoPrivacidade: c.versaoPrivacidade,
                    },
                  })
                }
              >
                Aceitar abertura
              </button>
            </>
          )}
        </section>
      ))}
      <h2>Aprovações de débito</h2>
      {dados.debitos.length === 0 && <p>Nenhum débito solicitado.</p>}
      {dados.debitos.map((d) => (
        <section className={estilos['cartao']} key={d.identificador}>
          <h3>
            {d.descricaoConta} · {formatarValor(d.valor, d.moeda)}
          </h3>
          <p>{d.referencia}</p>
          <p>
            {Object.keys(d.aprovacoes).length} de {d.titulares.length} aprovações ·{' '}
            {d.consumida ? 'Executado' : 'Pendente'}
          </p>
          {!d.consumida && !d.aprovacoes[dados.cliente] && (
            <button
              disabled={acao.isPending}
              onClick={() => acao.mutate({ caminho: `/debito/${d.identificador}/aprovar` })}
            >
              Aprovar este débito
            </button>
          )}
          {!d.consumida &&
            Object.keys(d.aprovacoes).length === d.titulares.length &&
            possuiOperacaoConjunta(d.identificador) && (
              <button disabled={retomar.isPending} onClick={() => retomar.mutate(d.identificador)}>
                Retomar operação aprovada
              </button>
            )}
          {!d.consumida && d.caminho === 'Execução automática' && (
            <p>Após todos aprovarem, a rotina pode executar novamente este débito.</p>
          )}
        </section>
      ))}
    </main>
  );
}
