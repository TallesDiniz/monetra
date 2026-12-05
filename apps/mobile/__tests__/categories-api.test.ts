import { createApiClient, createCategoriesApi } from '@financas/shared';

describe('categoriesApi query building', () => {
  const originalFetch = globalThis.fetch;

  afterEach(() => {
    globalThis.fetch = originalFetch;
    jest.restoreAllMocks();
  });

  it('lists categories filtered by type and includeArchived', async () => {
    const fetchMock = jest.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => [],
    });
    globalThis.fetch = fetchMock as unknown as typeof fetch;

    const client = createApiClient({ baseUrl: 'http://localhost:8080' });
    const api = createCategoriesApi(client);

    await api.list({ type: 'EXPENSE', includeArchived: false });

    expect(fetchMock).toHaveBeenCalledWith(
      'http://localhost:8080/api/v1/categories?type=EXPENSE&includeArchived=false',
      expect.objectContaining({ method: 'GET' })
    );
  });

  it('creates, renames, and archives categories via expected REST routes', async () => {
    const fetchMock = jest.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({
        id: 5,
        name: 'Pets',
        type: 'EXPENSE',
        archived: false,
        archivedAt: null,
        createdAt: '2027-03-10T12:00:00-03:00',
      }),
    });
    globalThis.fetch = fetchMock as unknown as typeof fetch;

    const client = createApiClient({ baseUrl: 'http://localhost:8080' });
    const api = createCategoriesApi(client);

    await api.create({ name: 'Pets', type: 'EXPENSE' });
    expect(fetchMock).toHaveBeenLastCalledWith(
      'http://localhost:8080/api/v1/categories',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({ name: 'Pets', type: 'EXPENSE' }),
      })
    );

    await api.rename(5, { name: 'Animais' });
    expect(fetchMock).toHaveBeenLastCalledWith(
      'http://localhost:8080/api/v1/categories/5',
      expect.objectContaining({
        method: 'PATCH',
        body: JSON.stringify({ name: 'Animais' }),
      })
    );

    await api.archive(5);
    expect(fetchMock).toHaveBeenLastCalledWith(
      'http://localhost:8080/api/v1/categories/5/archive',
      expect.objectContaining({ method: 'POST' })
    );
  });
});
