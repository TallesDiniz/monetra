import { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Modal,
  Pressable,
  RefreshControl,
  SafeAreaView,
  ScrollView,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Ionicons } from '@expo/vector-icons';
import {
  ApiError,
  extractDigitsToCents,
  formatCurrency,
  type AccountResponse,
} from '@financas/shared';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { ModalRouteShell } from '../../components/ModalRouteShell';
import { accountsApi } from '../../services/api';
import { emitDataChanged } from '../../services/data-events';

export default function MyAccountsModalScreen() {
  const router = useRouter();
  const [accounts, setAccounts] = useState<AccountResponse[]>([]);
  const [showArchived, setShowArchived] = useState(false);
  const [isLoading, setIsLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Create / Rename modal state
  const [formOpen, setFormOpen] = useState(false);
  const [editingAccount, setEditingAccount] = useState<AccountResponse | null>(
    null
  );
  const [accountName, setAccountName] = useState('');
  const [initialBalanceCents, setInitialBalanceCents] = useState(0);
  const [formError, setFormError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  // Archive confirmation state (B4)
  const [archiveTarget, setArchiveTarget] = useState<AccountResponse | null>(null);
  const [isArchiving, setIsArchiving] = useState(false);

  const fetchAccounts = useCallback(
    async (refreshing = false) => {
      if (refreshing) {
        setIsRefreshing(true);
      } else {
        setIsLoading(true);
      }
      setError(null);
      try {
        const list = await accountsApi.list(showArchived);
        setAccounts(list);
      } catch (err) {
        setError(
          err instanceof ApiError
            ? err.message
            : 'Não foi possível carregar suas contas.'
        );
      } finally {
        setIsLoading(false);
        setIsRefreshing(false);
      }
    },
    [showArchived]
  );

  useEffect(() => {
    void fetchAccounts(false);
  }, [fetchAccounts]);

  function openCreateModal() {
    setEditingAccount(null);
    setAccountName('');
    setInitialBalanceCents(0);
    setFormError(null);
    setFormOpen(true);
  }

  function openRenameModal(account: AccountResponse) {
    setEditingAccount(account);
    setAccountName(account.name);
    setInitialBalanceCents(account.initialBalanceCents);
    setFormError(null);
    setFormOpen(true);
  }

  async function handleSave() {
    setFormError(null);
    const trimmed = accountName.trim();
    if (!trimmed) {
      setFormError('Informe o nome da conta.');
      return;
    }

    setIsSaving(true);
    try {
      if (editingAccount) {
        await accountsApi.rename(editingAccount.id, { name: trimmed });
      } else {
        await accountsApi.create({
          name: trimmed,
          initialBalanceCents,
        });
      }
      setFormOpen(false);
      emitDataChanged();
      await fetchAccounts(false);
    } catch (err) {
      setFormError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível salvar a conta.'
      );
    } finally {
      setIsSaving(false);
    }
  }

  async function handleConfirmArchive() {
    if (!archiveTarget) {
      return;
    }
    setIsArchiving(true);
    setError(null);
    try {
      await accountsApi.archive(archiveTarget.id);
      setArchiveTarget(null);
      emitDataChanged();
      await fetchAccounts(false);
    } catch (err) {
      setError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível arquivar a conta.'
      );
      setArchiveTarget(null);
    } finally {
      setIsArchiving(false);
    }
  }

  async function handleUnarchive(account: AccountResponse) {
    setError(null);
    try {
      await accountsApi.unarchive(account.id);
      emitDataChanged();
      await fetchAccounts(false);
    } catch (err) {
      setError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível reativar a conta.'
      );
    }
  }

  const totalActiveBalanceCents = accounts
    .filter((acc) => !acc.archived)
    .reduce((sum, acc) => sum + acc.currentBalanceCents, 0);

  return (
    <ModalRouteShell escapeEnabled={!formOpen && archiveTarget === null}>
      <View style={{ flex: 1, minHeight: 0 }} className="flex-1 min-h-0 bg-brand-black">
        <View className="px-6 pt-6 pb-6 bg-brand-black">
          <View className="flex-row items-center justify-between">
            <Pressable
              onPress={() => router.back()}
              className="w-10 h-10 rounded-full bg-neutral-900 border border-neutral-800 items-center justify-center active:opacity-80"
            >
              <Ionicons name="close" size={20} color="#FFFFFF" />
            </Pressable>

            <Text className="font-poppins-semibold text-white text-base">
              Minhas contas
            </Text>

            <Pressable
              onPress={openCreateModal}
              className="bg-white rounded-full px-3.5 py-2 active:opacity-80"
            >
              <Text className="font-poppins-semibold text-brand-black text-xs">
                + Nova
              </Text>
            </Pressable>
          </View>

          <View className="mt-5">
            <Text className="font-poppins text-neutral-400 text-xs">
              Saldo consolidado (contas ativas)
            </Text>
            <Text className="font-poppins-bold text-white text-2xl mt-1">
              {formatCurrency(totalActiveBalanceCents)}
            </Text>
          </View>
        </View>

        <View
          style={{ flex: 1, minHeight: 0 }}
          className="flex-1 min-h-0 bg-brand-surface rounded-t-[32px] px-6 pt-6 overflow-hidden"
        >
          <View className="flex-row items-center justify-between mb-4">
            <Text className="font-poppins-semibold text-brand-black text-sm">
              Contas e carteiras
            </Text>
            <Pressable
              onPress={() => setShowArchived((prev) => !prev)}
              className="bg-white border border-brand-border rounded-full px-3 py-1.5 active:opacity-80"
            >
              <Text className="font-poppins-medium text-brand-black text-[11px]">
                {showArchived ? 'Ocultar arquivadas' : 'Mostrar arquivadas'}
              </Text>
            </Pressable>
          </View>

          {error ? (
            <View className="mb-4 rounded-2xl bg-red-50 border border-red-200 px-4 py-3">
              <Text className="font-poppins-medium text-red-600 text-xs">
                {error}
              </Text>
            </View>
          ) : null}

          {isLoading ? (
            <View className="flex-1 items-center justify-center">
              <ActivityIndicator size="large" color="#0A0A0A" />
            </View>
          ) : (
            <ScrollView
              style={{ flex: 1, minHeight: 0 }}
              showsVerticalScrollIndicator={false}
              contentContainerStyle={{ paddingBottom: 48, gap: 12 }}
              refreshControl={
                <RefreshControl
                  refreshing={isRefreshing}
                  onRefresh={() => void fetchAccounts(true)}
                  tintColor="#0A0A0A"
                />
              }
            >
              {accounts.map((acc) => (
                <View
                  key={acc.id}
                  className="bg-brand-card rounded-2xl p-4 border border-brand-border"
                >
                  <View className="flex-row items-center justify-between">
                    <View className="flex-1 pr-3">
                      <View className="flex-row items-center gap-2">
                        <Text className="font-poppins-semibold text-brand-black text-sm">
                          {acc.name}
                        </Text>
                        {acc.archived ? (
                          <View className="bg-brand-surface border border-brand-border rounded-full px-2 py-0.5">
                            <Text className="font-poppins text-brand-muted text-[10px]">
                              Arquivada
                            </Text>
                          </View>
                        ) : null}
                      </View>
                      <Text className="font-poppins text-brand-muted text-xs mt-1">
                        Saldo atual: {formatCurrency(acc.currentBalanceCents)}
                      </Text>
                    </View>

                    <View className="flex-row gap-2">
                      <Pressable
                        onPress={() => openRenameModal(acc)}
                        className="w-9 h-9 rounded-full bg-brand-surface border border-brand-border items-center justify-center active:opacity-80"
                      >
                        <Ionicons
                          name="pencil-outline"
                          size={16}
                          color="#0A0A0A"
                        />
                      </Pressable>
                      {!acc.archived ? (
                        <Pressable
                          onPress={() => setArchiveTarget(acc)}
                          accessibilityLabel="Arquivar conta"
                          className="w-9 h-9 rounded-full bg-brand-surface border border-brand-border items-center justify-center active:opacity-80"
                        >
                          <Ionicons
                            name="archive-outline"
                            size={16}
                            color="#0A0A0A"
                          />
                        </Pressable>
                      ) : (
                        <Pressable
                          onPress={() => void handleUnarchive(acc)}
                          accessibilityLabel="Reativar conta"
                          className="px-3 h-9 rounded-full bg-brand-black items-center justify-center active:opacity-80"
                        >
                          <Text className="font-poppins-semibold text-white text-[11px]">
                            Reativar
                          </Text>
                        </Pressable>
                      )}
                    </View>
                  </View>
                </View>
              ))}
            </ScrollView>
          )}
        </View>
      </View>

      <Modal
        visible={formOpen}
        transparent
        animationType="fade"
        onRequestClose={() => setFormOpen(false)}
      >
        <View className="flex-1 bg-black/60 items-center justify-center px-6">
          <View className="w-full max-w-md bg-white rounded-3xl p-6">
            <Text className="font-poppins-bold text-brand-black text-lg mb-4">
              {editingAccount ? 'Renomear conta' : 'Nova conta'}
            </Text>

            {formError ? (
              <View className="mb-3 rounded-xl bg-red-50 border border-red-200 px-3 py-2">
                <Text className="font-poppins-medium text-red-600 text-xs">
                  {formError}
                </Text>
              </View>
            ) : null}

            <Text className="font-poppins-medium text-brand-black text-xs mb-1.5">
              Nome da conta
            </Text>
            <TextInput
              value={accountName}
              onChangeText={setAccountName}
              onSubmitEditing={() => void handleSave()}
              returnKeyType="done"
              placeholder="Ex.: Nubank, Carteira, Itaú"
              placeholderTextColor="#737373"
              className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm mb-4"
            />

            {!editingAccount ? (
              <>
                <Text className="font-poppins-medium text-brand-black text-xs mb-1.5">
                  Saldo inicial
                </Text>
                <TextInput
                  value={formatCurrency(initialBalanceCents)}
                  onChangeText={(text) =>
                    setInitialBalanceCents(extractDigitsToCents(text))
                  }
                  onSubmitEditing={() => void handleSave()}
                  returnKeyType="done"
                  keyboardType="numeric"
                  className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins-semibold text-brand-black text-base mb-5"
                />
              </>
            ) : null}

            <View className="flex-row gap-3">
              <Pressable
                onPress={() => setFormOpen(false)}
                className="flex-1 bg-brand-surface border border-brand-border rounded-full py-3.5 items-center"
              >
                <Text className="font-poppins-semibold text-brand-black text-xs">
                  Cancelar
                </Text>
              </Pressable>
              <Pressable
                disabled={isSaving}
                onPress={() => void handleSave()}
                className="flex-1 bg-brand-black rounded-full py-3.5 items-center disabled:opacity-50"
              >
                {isSaving ? (
                  <ActivityIndicator color="#FFFFFF" />
                ) : (
                  <Text className="font-poppins-semibold text-white text-xs">
                    Salvar
                  </Text>
                )}
              </Pressable>
            </View>
          </View>
        </View>
      </Modal>

      <ConfirmDialog
        visible={archiveTarget !== null}
        title="Arquivar conta?"
        message={
          archiveTarget
            ? `A conta "${archiveTarget.name}" deixará de aparecer nos novos lançamentos, mas todo o histórico será preservado. Você poderá reativá-la quando quiser.`
            : ''
        }
        confirmLabel="Arquivar"
        isLoading={isArchiving}
        onConfirm={() => void handleConfirmArchive()}
        onCancel={() => setArchiveTarget(null)}
      />
    </ModalRouteShell>
  );
}
