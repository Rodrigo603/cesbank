import { useState } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { useParams } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import estilos from '../transferencia/transferencia.module.css';
import {
  atualizarLimites,
  consultaHistorico,
  consultaLimites,
  limitesApi,
  type ValoresLimites,
} from './limites-conta.api';

const dinheiro = (valor: string) => ({ valor, moeda: 'BRL' });
const formatarValor = (valor: string, moeda = 'BRL') =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: moeda }).format(Number(valor));
const formatarData = (valor?: string) =>
  valor ? new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(valor)) : 'A definir';

export const loader = ({ params }: { params: { conta?: string } }) => {
  const conta = params.conta ?? '';
  return Promise.all([
    clienteConsultas.ensureQueryData(consultaLimites(conta)),
    clienteConsultas.ensureQueryData(consultaHistorico(conta)),
  ]);
};

export function LimitesConta() {
  const { conta = '' } = useParams<{ conta?: string }>();
  const { data } = useSuspenseQuery(consultaLimites(conta));
  const { data: historico } = useSuspenseQuery(consultaHistorico(conta));
  const { publicar } = useNotificacoes();
  const [valores, setValores] = useState<ValoresLimites>(data.valoresVigentes);
  const [codigo, setCodigo] = useState('');

  const solicitar = useMutation({
    mutationFn: () => limitesApi.solicitar(conta, valores),
    onSuccess: () => publicar('sucesso', 'Solicitação registrada. Confira o código de 6 dígitos nas suas notificações.'),
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  const confirmar = useMutation({
    mutationFn: () => limitesApi.confirmar(data.identificador, codigo),
    onSuccess: async () => {
      await atualizarLimites(conta);
      setCodigo('');
      publicar('sucesso', 'Limites confirmados.');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });

  const campo = (nome: keyof ValoresLimites, rotulo: string, ajuda: string) => (
    <label key={nome}>
      <span>{rotulo}</span>
      <input
        aria-describedby={`${nome}-ajuda`}
        value={valores[nome].valor}
        inputMode="decimal"
        type="number"
        min="0"
        step="0.01"
        required
        onChange={(e) => setValores({ ...valores, [nome]: dinheiro(e.target.value) })}
      />
      <small id={`${nome}-ajuda`}>{ajuda}</small>
    </label>
  );

  return (
    <main className={estilos['tela']}>
      <h1>Ver e alterar limites</h1>
      <p>
        Conta <strong>{data.conta}</strong>. Ajuste os valores abaixo e confirme a solicitação com
        o segundo fator.
      </p>

      <section className={estilos['cartao']} aria-labelledby="limites-atuais">
        <h2 id="limites-atuais">Limites vigentes</h2>
        <dl className={estilos['dados']}>
          <dt>Diário</dt><dd>{formatarValor(data.valoresVigentes.diario.valor)}</dd>
          <dt>Por transação</dt><dd>{formatarValor(data.valoresVigentes.porTransacao.valor)}</dd>
          <dt>Noturno</dt><dd>{formatarValor(data.valoresVigentes.noturno.valor)}</dd>
          <dt>Saque</dt><dd>{formatarValor(data.valoresVigentes.saque.valor)}</dd>
        </dl>
      </section>

      <section className={estilos['cartao']} aria-labelledby="solicitar-limites">
        <h2 id="solicitar-limites">Solicitar alteração</h2>
        <p>Reduções podem valer imediatamente. Aumentos respeitam a carência definida pelo banco.</p>
        <form onSubmit={(e) => { e.preventDefault(); solicitar.mutate(); }}>
          <fieldset className={estilos['campos']}>
            <legend className="visually-hidden">Novos valores dos limites</legend>
            {campo('diario', 'Limite diário', 'Valor máximo movimentado no dia.')}
            {campo('porTransacao', 'Limite por transação', 'Valor máximo de uma única operação.')}
            {campo('noturno', 'Limite noturno', 'Aplicado entre 20h e 6h.')}
            {campo('saque', 'Limite de saque', 'Valor máximo permitido para saques.')}
          </fieldset>
          <div className={estilos['acoes']}>
            <button type="submit" disabled={solicitar.isPending}>
              {solicitar.isPending ? 'Enviando...' : 'Solicitar alteração'}
            </button>
          </div>
        </form>
      </section>

      <section className={estilos['cartao']} aria-labelledby="confirmar-limites">
        <h2 id="confirmar-limites">Confirmar alteração</h2>
        <p>Informe o código de 6 dígitos enviado para suas notificações. Ele expira em 5 minutos.</p>
        <form onSubmit={(e) => { e.preventDefault(); confirmar.mutate(); }}>
          <fieldset className={estilos['campos']}>
            <legend className="visually-hidden">Código do segundo fator</legend>
            <label>
              <span>Código de confirmação</span>
              <input
                value={codigo}
                inputMode="numeric"
                pattern="[0-9]{6}"
                minLength={6}
                maxLength={6}
                autoComplete="one-time-code"
                required
                onChange={(e) => setCodigo(e.target.value.replace(/\D/g, ''))}
              />
            </label>
          </fieldset>
          <div className={estilos['acoes']}>
            <button type="submit" disabled={confirmar.isPending || codigo.length !== 6}>
              {confirmar.isPending ? 'Confirmando...' : 'Confirmar alteração'}
            </button>
          </div>
        </form>
      </section>

      <section className={estilos['cartao']} aria-labelledby="historico-limites">
        <h2 id="historico-limites">Histórico de alterações</h2>
        {historico.length === 0 ? (
          <p>Nenhuma alteração registrada.</p>
        ) : (
          <table className={estilos['tabela']}>
            <thead><tr><th>Limite</th><th>Anterior</th><th>Solicitado</th><th>Situação</th><th>Vigência</th></tr></thead>
            <tbody>{historico.map((alteracao, i) => (
              <tr key={`${alteracao.limite}-${alteracao.solicitadaEm}-${i}`}>
                <td>{alteracao.limite}</td>
                <td className={estilos['valor']}>{formatarValor(alteracao.valorAnterior.valor)}</td>
                <td className={estilos['valor']}>{formatarValor(alteracao.valorSolicitado.valor)}</td>
                <td><span className={estilos['situacao']} data-situacao={alteracao.situacao}>{alteracao.situacao}</span></td>
                <td>{formatarData(alteracao.vigenciaEm)}</td>
              </tr>
            ))}</tbody>
          </table>
        )}
      </section>
    </main>
  );
}
