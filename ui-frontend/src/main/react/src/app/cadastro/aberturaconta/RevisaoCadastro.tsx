import { useState } from 'react';
import { useSuspenseQuery, useMutation, queryOptions } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { chamarApi, clienteConsultas, mensagemErro } from '../../../d5';
import estilos from './abertura-conta.module.css';

interface Pendente {
  identificador: string;
  nome: string;
  cpf: string;
  documentos: {
    tipo: string;
    numero: string;
    cpf: string;
    validade: string;
    nomeArquivo: string;
    conteudoBase64: string;
  }[];
}
const consulta = queryOptions({
  queryKey: ['F5', 'revisao'],
  queryFn: ({ signal }) =>
    chamarApi<Pendente[]>('/backend/cadastro/solicitacao-abertura-conta/revisao', { signal }),
  retry: false,
});
export async function loader() {
  return clienteConsultas.ensureQueryData(consulta);
}

export function RevisaoCadastro() {
  const { data } = useSuspenseQuery(consulta);
  const [id, setId] = useState('');
  const [concluida, setConcluida] = useState('');
  const selecionada = data.find((p) => p.identificador === id);
  const { register, handleSubmit, reset } = useForm<{
    documentosCompativeis: boolean;
    restricoes: string;
    justificativa: string;
  }>();
  const revisao = useMutation({
    mutationFn: (d: {
      documentosCompativeis: boolean;
      restricoes: string;
      justificativa: string;
    }) =>
      chamarApi<{ situacao: string }>(
        `/backend/cadastro/solicitacao-abertura-conta/${id}/revisar`,
        {
          method: 'POST',
          corpo: {
            ...d,
            restricoes: d.restricoes
              .split('\n')
              .map((r) => r.trim())
              .filter(Boolean),
          },
        },
      ),
    onSuccess: async (r) => {
      setConcluida(`Decisão registrada: ${r.situacao.replaceAll('_', ' ')}.`);
      setId('');
      reset();
      await clienteConsultas.invalidateQueries({ queryKey: ['F5', 'revisao'] });
    },
  });
  return (
    <main className={estilos['tela']}>
      <h1>Revisar abertura de conta</h1>
      <p>
        Examine os documentos e registre o resultado da verificação cadastral. A decisão fica
        auditada com seu usuário e horário.
      </p>
      {concluida && <p role="status">{concluida}</p>}
      {data.length === 0 ? (
        <p>Nenhuma solicitação pendente.</p>
      ) : (
        <label>
          Solicitação
          <select
            value={id}
            onChange={(e) => {
              setId(e.target.value);
              reset();
              revisao.reset();
            }}
          >
            <option value="">Selecione</option>
            {data.map((p) => (
              <option key={p.identificador} value={p.identificador}>
                {p.identificador} · {p.nome}
              </option>
            ))}
          </select>
        </label>
      )}
      {selecionada && (
        <section className={estilos['cartao']}>
          <h2>{selecionada.nome}</h2>
          <p>CPF: {selecionada.cpf}</p>
          <ul>
            {selecionada.documentos.map((d, i) => (
              <li key={i}>
                {d.tipo} · número {d.numero} · validade {d.validade} · CPF {d.cpf}{' '}
                <a
                  download={d.nomeArquivo}
                  href={`data:application/octet-stream;base64,${d.conteudoBase64}`}
                >
                  Baixar documento {i + 1}
                </a>
              </li>
            ))}
          </ul>
          <form onSubmit={handleSubmit((d) => revisao.mutate(d))}>
            <label>
              <span>
                <input type="checkbox" {...register('documentosCompativeis')} /> Conferi os anexos e
                os documentos são compatíveis com o CPF
              </span>
            </label>
            <label>
              Restrições encontradas (uma por linha; vazio somente após consulta sem restrições)
              <textarea {...register('restricoes')} />
            </label>
            <label>
              Justificativa e fonte da verificação
              <textarea
                required
                {...register('justificativa', {
                  required: true,
                  validate: (v) => v.trim().length > 0,
                })}
              />
            </label>
            {revisao.isError && <p role="alert">{mensagemErro(revisao.error)}</p>}
            <button disabled={revisao.isPending} type="submit">
              {revisao.isPending ? 'Registrando…' : 'Registrar revisão e analisar'}
            </button>
          </form>
        </section>
      )}
    </main>
  );
}
