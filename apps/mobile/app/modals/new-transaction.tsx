import { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  SafeAreaView,
  ScrollView,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useLocalSearchParams, useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Ionicons } from '@expo/vector-icons';
import {
  ApiError,
  extractDigitsToCents,
  formatCurrency,
  getTodayIsoDate,
  validateTransactionForm,
  type AccountResponse,
  type TransactionFormErrors,
  type TransactionType,
} from '@financas/shared';
import { CategorySelectorCard } from '../../components/CategorySelectorCard';
import { accountsApi, transactionsApi } from '../../services/api';

export default function NewTransactionModalScreen() {
  const router = useRouter();
  const params = useLocalSearchParams<{ transactionId?: string }>();
  const editingId = params.transactionId ? Number(params.transactionId) : null;
  const isEditing = editingId !== null && Number.isInteger(editingId);

  const [type, setType] = useState<TransactionType>('EXPENSE');
  const [amountCents, setAmountCents] = useState<number>(0);
  const [description, setDescription] = useState('');
  const [date, setDate] = useState(getTodayIsoDate());
  const [accounts, setAccounts] = useState<AccountResponse[]>([]);
  const [accountId, setAccountId] = useState<number | null>(null);
  const [categoryId, setCategoryId] = useState<number | null>(null);

  const [isLoadingInitial, setIsLoadingInitial] = useState(true);
  const [fieldErrors, setFieldErrors] = useState<TransactionFormErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    let active = true;

    async function loadInitialData() {
      setIsLoadingInitial(true);
      setFormError(null);
      try {
        const activeAccounts = await accountsApi.list(false);
        if (!active) {
          return;
        }
        setAccounts(activeAccounts);

        if (isEditing && editingId !== null) {
          const existing = await transactionsApi.findById(editingId);
          if (!active) {
            return;
          }
          setType(existing.type);
          setAmountCents(existing.amountCents);
          setDescription(existing.description);
          setDate(existing.date);
          setAccountId(existing.accountId);
          setCategoryId(existing.categoryId);
        } else if (activeAccounts.length > 0) {
          setAccountId(activeAccounts[0].id);
        }
      } catch (err) {
        if (!active) {
          return;
        }
        setFormError(
          err instanceof ApiError
            ? err.message
            : 'Não foi possível carregar os dados iniciais.'
        );
      } finally {
        if (active) {
          setIsLoadingInitial(false);
        }
      }
    }

    void loadInitialData();

    return () => {
      active = false;
    };
  }, [editingId, isEditing]);

  function handleChangeType(nextType: TransactionType) {
    if (nextType === type) {
      return;
    }
    setType(nextType);
    setCategoryId(null);
    setFieldErrors((prev) => ({ ...prev, categoryId: undefined }));
  }

  function handleChangeAmount(text: string) {
    setAmountCents(extractDigitsToCents(text));
    if (fieldErrors.amountCents) {
      setFieldErrors((prev) => ({ ...prev, amountCents: undefined }));
    }
  }

  async function handleSubmit() {
    setFormError(null);
    const errors = validateTransactionForm({
      amountCents,
      description,
      date,
      accountId,
      categoryId,
    });
    setFieldErrors(errors);

    if (Object.keys(errors).length > 0 || accountId === null || categoryId === null) {
      return;
    }

    setIsSubmitting(true);
    try {
      const payload = {
        type,
        accountId,
        categoryId,
        description: description.trim(),
        amountCents,
        date: date.trim(),
      };

      if (isEditing && editingId !== null) {
        await transactionsApi.update(editingId, payload);
      } else {
        await transactionsApi.create(payload);
      }

      router.back();
    } catch (err) {
      if (err instanceof ApiError) {
        setFormError(err.message);
      } else {
        setFormError('Não foi possível salvar a transação. Tente novamente.');
      }
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <SafeAreaView className="flex-1 bg-brand-black">
      <StatusBar style="light" />
      <KeyboardAvoidingView
        className="flex-1 bg-brand-black"
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <View className="px-6 pt-6 pb-6 bg-brand-black">
          <View className="flex-row items-center justify-between mb-5">
            <Pressable
              onPress={() => router.back()}
              className="w-10 h-10 rounded-full bg-neutral-900 items-center justify-center"
            >
              <Ionicons name="arrow-back" size={20} color="#FFFFFF" />
            </Pressable>
            <Text className="font-poppins-semibold text-white text-lg">
              {isEditing ? 'Editar transação' : 'Nova transação'}
            </Text>
            <View className="w-10" />
          </View>

          <View className="flex-row bg-neutral-900 rounded-full p-1">
            <Pressable
              onPress={() => handleChangeType('EXPENSE')}
              className={
                type === 'EXPENSE'
                  ? 'flex-1 bg-white rounded-full py-2.5 items-center'
                  : 'flex-1 rounded-full py-2.5 items-center'
              }
            >
              <Text
                className={
                  type === 'EXPENSE'
                    ? 'font-poppins-semibold text-brand-black text-sm'
                    : 'font-poppins text-neutral-400 text-sm'
                }
              >
                Despesa
              </Text>
            </Pressable>

            <Pressable
              onPress={() => handleChangeType('INCOME')}
              className={
                type === 'INCOME'
                  ? 'flex-1 bg-white rounded-full py-2.5 items-center'
                  : 'flex-1 rounded-full py-2.5 items-center'
              }
            >
              <Text
                className={
                  type === 'INCOME'
                    ? 'font-poppins-semibold text-brand-black text-sm'
                    : 'font-poppins text-neutral-400 text-sm'
                }
              >
                Receita
              </Text>
            </Pressable>
          </View>
        </View>

        <View className="flex-1 bg-brand-surface rounded-t-[32px]">
          {isLoadingInitial ? (
            <View className="flex-1 items-center justify-center">
              <ActivityIndicator size="large" color="#0A0A0A" />
            </View>
          ) : (
            <ScrollView
              contentContainerClassName="px-6 pt-7 pb-10"
              keyboardShouldPersistTaps="handled"
            >
              <View className="w-full max-w-lg self-center gap-5">
                {formError ? (
                  <View className="rounded-2xl bg-neutral-200 border border-neutral-400 px-4 py-3">
                    <Text className="font-poppins-medium text-brand-black text-xs">
                      {formError}
                    </Text>
                  </View>
                ) : null}

                <View className="bg-brand-card rounded-2xl p-5 border border-brand-border">
                  <Text className="font-poppins-medium text-brand-muted text-xs mb-1">
                    Valor
                  </Text>
                  <TextInput
                    value={formatCurrency(amountCents)}
                    onChangeText={handleChangeAmount}
                    keyboardType="number-pad"
                    editable={!isSubmitting}
                    className="font-poppins-bold text-brand-black text-3xl py-1"
                  />
                  {fieldErrors.amountCents ? (
                    <Text className="font-poppins text-neutral-700 text-xs mt-1">
                      {fieldErrors.amountCents}
                    </Text>
                  ) : null}
                </View>

                <View className="bg-brand-card rounded-2xl p-5 border border-brand-border gap-4">
                  <View>
                    <Text className="font-poppins-medium text-brand-black text-sm mb-2">
                      Descrição
                    </Text>
                    <TextInput
                      value={description}
                      onChangeText={setDescription}
                      placeholder="Ex.: Supermercado, Salário..."
                      placeholderTextColor="#9CA3AF"
                      editable={!isSubmitting}
                      className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                    />
                    {fieldErrors.description ? (
                      <Text className="font-poppins text-neutral-700 text-xs mt-1.5">
                        {fieldErrors.description}
                      </Text>
                    ) : null}
                  </View>

                  <View>
                    <Text className="font-poppins-medium text-brand-black text-sm mb-2">
                      Data (AAAA-MM-DD)
                    </Text>
                    <TextInput
                      value={date}
                      onChangeText={setDate}
                      placeholder="2027-03-10"
                      placeholderTextColor="#9CA3AF"
                      editable={!isSubmitting}
                      className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                    />
                    {fieldErrors.date ? (
                      <Text className="font-poppins text-neutral-700 text-xs mt-1.5">
                        {fieldErrors.date}
                      </Text>
                    ) : null}
                  </View>
                </View>

                <View className="bg-brand-card rounded-2xl p-5 border border-brand-border">
                  <Text className="font-poppins-semibold text-brand-black text-base mb-3">
                    Conta
                  </Text>
                  <View className="flex-row flex-wrap gap-2">
                    {accounts.map((account) => {
                      const selected = account.id === accountId;
                      return (
                        <Pressable
                          key={account.id}
                          onPress={() => {
                            setAccountId(account.id);
                            setFieldErrors((prev) => ({ ...prev, accountId: undefined }));
                          }}
                          className={
                            selected
                              ? 'rounded-full px-4 py-2 bg-brand-black border border-brand-black'
                              : 'rounded-full px-4 py-2 bg-brand-surface border border-brand-border'
                          }
                        >
                          <Text
                            className={
                              selected
                                ? 'font-poppins-medium text-white text-sm'
                                : 'font-poppins text-brand-black text-sm'
                            }
                          >
                            {account.name}
                          </Text>
                        </Pressable>
                      );
                    })}
                  </View>
                  {fieldErrors.accountId ? (
                    <Text className="font-poppins text-neutral-700 text-xs mt-2">
                      {fieldErrors.accountId}
                    </Text>
                  ) : null}
                </View>

                <View>
                  <CategorySelectorCard
                    type={type}
                    selectedCategoryId={categoryId}
                    onSelectCategory={(cat) => {
                      setCategoryId(cat ? cat.id : null);
                      setFieldErrors((prev) => ({ ...prev, categoryId: undefined }));
                    }}
                  />
                  {fieldErrors.categoryId ? (
                    <Text className="font-poppins text-neutral-700 text-xs mt-2 px-1">
                      {fieldErrors.categoryId}
                    </Text>
                  ) : null}
                </View>

                <Pressable
                  onPress={() => void handleSubmit()}
                  disabled={isSubmitting}
                  className="bg-brand-black rounded-full py-4 items-center justify-center mt-2 active:opacity-80"
                >
                  {isSubmitting ? (
                    <ActivityIndicator color="#FFFFFF" />
                  ) : (
                    <Text className="font-poppins-semibold text-white text-base">
                      {isEditing ? 'Salvar alterações' : 'Salvar transação'}
                    </Text>
                  )}
                </Pressable>
              </View>
            </ScrollView>
          )}
        </View>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
