import { useState } from 'react';
import { useMutation, useQuery } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Alert, Button, Form } from 'react-bootstrap';
import { useNotificacoes } from '../../d5';
import { mensagemErro } from '../../d5/api';
import { clienteConsultas } from '../../d5/cliente-consultas';
import {
  agendarBoleto,
  cancelarAgendamento,
  confirmarBoleto,
  consultaBoletos,
  consultaComprovante,
  consultaEvidencias,
  consultaPrevia,
  manterRejeicao,
  type Boleto,
  type Resultado,
} from './boleto-api';
import { exibirData, exibirValor } from './formatacao-boleto';

interface FormularioPagamento {
  conta: string;
  dataExecucao: string;
}

export function PagamentoBoleto({ boleto, aoManter }: { boleto: Boleto; aoManter: () => void }) {
  const { publicar } = useNotificacoes();
  const [aceitouRecurso, aceitarRecurso] = useState(false);
  const [resultado, registrarResultado] = useState<Resultado | null>(null);
  const [cancelado, registrarCancelamento] = useState(false);
  const [modo, mudarModo] = useState<'pagamento' | 'agendamento'>('pagamento');
  const { register, handleSubmit } = useForm<FormularioPagamento>();
  const { identificador, situacao } = boleto;
  const possuiRecurso = situacao === 'REJEITADO_RECORRIDO';
  const evidencias = useQuery({ ...consultaEvidencias(identificador), enabled: possuiRecurso });
  const podePagar = situacao === 'EM_ABERTO' || (possuiRecurso && aceitouRecurso);
  const previa = useQuery({ ...consultaPrevia(boleto), enabled: podePagar && resultado === null });
  const comprovante = useQuery({
    ...consultaComprovante(identificador),
    enabled: resultado?.situacao === 'LIQUIDADO',
  });
  const exibirErro = (erro: unknown) => publicar('erro', mensagemErro(erro));
  const atualizarLista = () =>
    clienteConsultas.invalidateQueries({ queryKey: consultaBoletos.queryKey });

  const pagamento = useMutation({
    mutationFn: ({ conta, dataExecucao }: FormularioPagamento) => {
      if (modo === 'agendamento') {
        return agendarBoleto(identificador, conta.trim(), dataExecucao);
      }
      if (!previa.data) throw new Error('Consulte a prévia antes de pagar.');
      return confirmarBoleto(boleto, conta.trim(), previa.data);
    },
    onSuccess: async (resposta) => {
      registrarResultado(resposta);
      await atualizarLista();
    },
    onError: (erro) => {
      exibirErro(erro);
      if (modo === 'pagamento') void previa.refetch();
    },
  });
  const manter = useMutation({
    mutationFn: () => manterRejeicao(identificador),
    onSuccess: async () => {
      aoManter();
      await atualizarLista();
    },
    onError: exibirErro,
  });
  const cancelar = useMutation({
    mutationFn: cancelarAgendamento,
    onSuccess: () => registrarCancelamento(true),
    onError: exibirErro,
  });

  if (resultado) {
    if (resultado.situacao === 'PROGRAMADO') {
      return (
        <Alert variant={cancelado ? 'secondary' : 'success'} className="mb-0">
          {cancelado ? 'Agendamento cancelado.' : `Agendado para ${exibirData(resultado.data)}.`}
          {!cancelado && resultado.agendamento && (
            <Button
              className="d-block mt-2"
              size="sm"
              variant="outline-danger"
              disabled={cancelar.isPending}
              onClick={() => {
                if (resultado.agendamento) cancelar.mutate(resultado.agendamento);
              }}
            >
              Cancelar agendamento
            </Button>
          )}
        </Alert>
      );
    }
    return (
      <>
        <Alert variant="success">Pagamento efetuado em {exibirData(resultado.data)}.</Alert>
        {comprovante.isError && <Alert variant="danger">{mensagemErro(comprovante.error)}</Alert>}
        {comprovante.data && (
          <section>
            <h3 className="h6">Comprovante</h3>
            <dl>
              <dt>Código de autenticação</dt>
              <dd className="text-break">{comprovante.data.codigoAutenticacao}</dd>
              <dt>Linha digitável</dt>
              <dd className="text-break">{comprovante.data.linhaDigitavel}</dd>
              <dt>Valor nominal</dt>
              <dd>{exibirValor(comprovante.data.valorNominal)}</dd>
              <dt>Multa</dt>
              <dd>{exibirValor(comprovante.data.multa)}</dd>
              <dt>Juros</dt>
              <dd>{exibirValor(comprovante.data.juros)}</dd>
              <dt>Desconto</dt>
              <dd>{exibirValor(comprovante.data.desconto)}</dd>
              <dt>Valor pago</dt>
              <dd>{exibirValor(comprovante.data.valorPago)}</dd>
            </dl>
          </section>
        )}
      </>
    );
  }

  return (
    <>
      {possuiRecurso && (
        <section className="border-top pt-3">
          <h3 className="h6">Recurso do beneficiário</h3>
          {evidencias.isError && <Alert variant="danger">{mensagemErro(evidencias.error)}</Alert>}
          {evidencias.data && (
            <>
              <p>{evidencias.data.justificativa}</p>
              <ul>
                {evidencias.data.anexos.map((anexo, indice) => (
                  <li key={indice}>{anexo}</li>
                ))}
              </ul>
              <div className="d-flex flex-wrap gap-2 mb-3">
                <Button
                  size="sm"
                  variant="outline-secondary"
                  disabled={pagamento.isPending || manter.isPending}
                  onClick={() => manter.mutate()}
                >
                  Manter rejeição
                </Button>
                <Button
                  size="sm"
                  variant="outline-primary"
                  disabled={aceitouRecurso || manter.isPending}
                  onClick={() => aceitarRecurso(true)}
                >
                  Prosseguir para pagamento
                </Button>
              </div>
            </>
          )}
        </section>
      )}
      {podePagar && (
        <Form onSubmit={handleSubmit((dados) => pagamento.mutate(dados))}>
          {situacao === 'EM_ABERTO' && (
            <Form.Group controlId="boleto-modo" className="mb-3">
              <Form.Label>Operação</Form.Label>
              <Form.Select
                value={modo}
                disabled={pagamento.isPending}
                onChange={(evento) =>
                  mudarModo(evento.target.value === 'agendamento' ? 'agendamento' : 'pagamento')
                }
              >
                <option value="pagamento">Pagar boleto</option>
                <option value="agendamento">Agendar pagamento</option>
              </Form.Select>
            </Form.Group>
          )}
          {modo === 'pagamento' && previa.isError && (
            <Alert variant="danger">{mensagemErro(previa.error)}</Alert>
          )}
          {modo === 'pagamento' && previa.data && (
            <dl className="row border-top pt-3">
              <dt className="col-sm-6">Liquidação</dt>
              <dd className="col-sm-6">{exibirData(previa.data.dataLiquidacao)}</dd>
              <dt className="col-sm-6">Multa e juros</dt>
              <dd className="col-sm-6">
                {exibirValor(previa.data.multa)} e {exibirValor(previa.data.juros)}
              </dd>
              <dt className="col-sm-6">Desconto</dt>
              <dd className="col-sm-6">{exibirValor(previa.data.desconto)}</dd>
              <dt className="col-sm-6">Total a pagar</dt>
              <dd className="col-sm-6 fw-semibold">{exibirValor(previa.data.total)}</dd>
            </dl>
          )}
          {modo === 'agendamento' && (
            <Form.Group className="mb-3" controlId="boleto-data">
              <Form.Label>Data do agendamento</Form.Label>
              <Form.Control
                type="date"
                max={boleto.vencimento}
                required
                {...register('dataExecucao')}
              />
            </Form.Group>
          )}
          <Form.Group className="mb-3" controlId="boleto-conta">
            <Form.Label>Identificador da conta pagadora</Form.Label>
            <Form.Control required {...register('conta', { required: true })} />
          </Form.Group>
          <Button
            type="submit"
            disabled={
              manter.isPending ||
              pagamento.isPending ||
              (modo === 'pagamento' && (!previa.data || previa.isFetching || previa.isError))
            }
          >
            {modo === 'agendamento' ? 'Confirmar agendamento' : 'Confirmar pagamento'}
          </Button>
        </Form>
      )}
    </>
  );
}
