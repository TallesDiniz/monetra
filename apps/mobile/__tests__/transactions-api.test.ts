import { createApiClient, createTransactionsApi } from '@financas/shared';

describe('transactionsApi', () => {
  const originalFetch = globalThis.fetch;

  afterEach(() => {
    globalThis.fetch = originalFetch;
    jest.restoreAllMocks();
  });

  it('builds query parameters for filtered transaction listing', async () => {
    const fetchMock = jest.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => [],
    });
    globalThis.fetch = fetchMock as unknown as typeof fetch;

    const client = createApiClient({ baseUrl: 'http://localhost:8080' });
    const api = createTransactionsApi(client);

    await api.list({
      year: 2027,
      month: 3,
      type: 'EXPENSE',
      accountId: 1,
      categoryId: 2,
    });

    expect(fetchMock).toHaveBeenCalledWith(
      'http://localhost:8080/api/v1/transactions?year=2027&month=3&type=EXPENSE&accountId=1&categoryId=2',
      expect.objectContaining({ method: 'GET' })
    );
  });

  it('sends integer cents payload on create', async () => {
    const fetchMock = jest.fn().mockResolvedValue({
      ok: true,
      status: 201,
      json: async () => ({ id: 10 }),
    });
    globalThis.fetch = fetchMock as unknown as typeof fetch;

    const client = createApiClient({ baseUrl: 'http://localhost:8080' });
    const api = createTransactionsApi(client);

    const payload = {
      type: 'EXPENSE' as const,
      accountId: 1,
      categoryId: 2,
      description: 'Supermercado',
      amountCents: 12590,
      date: '2027-03-10',
    };

    await api.create(payload);

    expect(fetchMock).toHaveBeenCalledWith(
      'http://localhost:8080/api/v1/transactions',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify(payload),
      })
    );
  });
});
