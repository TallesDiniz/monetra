import { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Modal,
  Pressable,
  Text,
  TextInput,
  View,
} from 'react-native';
import {
  ApiError,
  validateCategoryName,
  type CategoryResponse,
  type CategoryType,
} from '@financas/shared';
import { categoriesApi } from '../services/api';

export interface CategorySelectorCardProps {
  type: CategoryType;
  selectedCategoryId: number | null;
  onSelectCategory: (category: CategoryResponse | null) => void;
}

type ModalMode = 'closed' | 'create' | 'actions' | 'rename';

export function CategorySelectorCard({
  type,
  selectedCategoryId,
  onSelectCategory,
}: CategorySelectorCardProps) {
  const [categories, setCategories] = useState<CategoryResponse[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [modalMode, setModalMode] = useState<ModalMode>('closed');
  const [lastFormMode, setLastFormMode] = useState<'create' | 'rename'>('create');
  const [activeCategory, setActiveCategory] = useState<CategoryResponse | null>(null);
  const [nameInput, setNameInput] = useState('');
  const [modalError, setModalError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const fetchCategories = useCallback(async () => {
    setIsLoading(true);
    setLoadError(null);
    try {
      const list = await categoriesApi.list({ type, includeArchived: false });
      setCategories(list);
    } catch (err) {
      if (err instanceof ApiError) {
        setLoadError(err.message);
      } else {
        setLoadError('Não foi possível carregar as categorias.');
      }
    } finally {
      setIsLoading(false);
    }
  }, [type]);

  useEffect(() => {
    void fetchCategories();
  }, [fetchCategories]);

  function openCreateModal() {
    setActiveCategory(null);
    setNameInput('');
    setModalError(null);
    setLastFormMode('create');
    setModalMode('create');
  }

  function openActionsModal(category: CategoryResponse) {
    setActiveCategory(category);
    setModalError(null);
    setModalMode('actions');
  }

  function openRenameModal() {
    if (!activeCategory) {
      return;
    }
    setNameInput(activeCategory.name);
    setModalError(null);
    setLastFormMode('rename');
    setModalMode('rename');
  }

  function closeModal() {
    if (isSubmitting) {
      return;
    }
    setModalMode('closed');
    setActiveCategory(null);
    setNameInput('');
    setModalError(null);
  }

  async function handleCreate() {
    const validationError = validateCategoryName(nameInput);
    if (validationError) {
      setModalError(validationError);
      return;
    }

    setIsSubmitting(true);
    setModalError(null);
    try {
      const created = await categoriesApi.create({
        name: nameInput.trim(),
        type,
      });
      setCategories((prev) =>
        [...prev, created].sort((a, b) => a.name.localeCompare(b.name, 'pt-BR'))
      );
      onSelectCategory(created);
      setModalMode('closed');
      setNameInput('');
    } catch (err) {
      if (err instanceof ApiError) {
        setModalError(err.message);
      } else {
        setModalError('Não foi possível criar a categoria.');
      }
    } finally {
      setIsSubmitting(false);
    }
  }

  async function handleRename() {
    if (!activeCategory) {
      return;
    }
    const validationError = validateCategoryName(nameInput);
    if (validationError) {
      setModalError(validationError);
      return;
    }

    setIsSubmitting(true);
    setModalError(null);
    try {
      const updated = await categoriesApi.rename(activeCategory.id, {
        name: nameInput.trim(),
      });
      setCategories((prev) =>
        prev
          .map((item) => (item.id === updated.id ? updated : item))
          .sort((a, b) => a.name.localeCompare(b.name, 'pt-BR'))
      );
      if (selectedCategoryId === updated.id) {
        onSelectCategory(updated);
      }
      setModalMode('closed');
      setActiveCategory(null);
      setNameInput('');
    } catch (err) {
      if (err instanceof ApiError) {
        setModalError(err.message);
      } else {
        setModalError('Não foi possível renomear a categoria.');
      }
    } finally {
      setIsSubmitting(false);
    }
  }

  async function handleArchive() {
    if (!activeCategory) {
      return;
    }

    setIsSubmitting(true);
    setModalError(null);
    try {
      await categoriesApi.archive(activeCategory.id);
      setCategories((prev) => prev.filter((item) => item.id !== activeCategory.id));
      if (selectedCategoryId === activeCategory.id) {
        onSelectCategory(null);
      }
      setModalMode('closed');
      setActiveCategory(null);
    } catch (err) {
      if (err instanceof ApiError) {
        setModalError(err.message);
      } else {
        setModalError('Não foi possível arquivar a categoria.');
      }
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <View className="bg-brand-card rounded-2xl p-5 border border-brand-border">
      <View className="flex-row items-center justify-between mb-1">
        <Text className="font-poppins-semibold text-brand-black text-base">
          Categoria
        </Text>
        <Text className="font-poppins text-brand-muted text-xs">
          {type === 'EXPENSE' ? 'Despesa' : 'Receita'}
        </Text>
      </View>

      <Text className="font-poppins text-brand-muted text-xs mb-4">
        Segure uma categoria para editar o nome ou arquivar
      </Text>

      {isLoading ? (
        <View className="py-4 items-center">
          <ActivityIndicator color="#0A0A0A" />
        </View>
      ) : loadError ? (
        <View className="py-2">
          <Text className="font-poppins text-brand-black text-xs mb-3">
            {loadError}
          </Text>
          <Pressable
            onPress={() => void fetchCategories()}
            className="self-start bg-brand-black rounded-full px-4 py-2"
          >
            <Text className="font-poppins-medium text-white text-xs">
              Tentar novamente
            </Text>
          </Pressable>
        </View>
      ) : (
        <View className="flex-row flex-wrap gap-2">
          {categories.map((category) => {
            const isSelected = category.id === selectedCategoryId;
            return (
              <Pressable
                key={category.id}
                onPress={() => onSelectCategory(category)}
                onLongPress={() => openActionsModal(category)}
                delayLongPress={350}
                className={
                  isSelected
                    ? 'rounded-full px-4 py-2 bg-brand-black border border-brand-black'
                    : 'rounded-full px-4 py-2 bg-brand-surface border border-brand-border'
                }
              >
                <Text
                  className={
                    isSelected
                      ? 'font-poppins-medium text-white text-sm'
                      : 'font-poppins text-brand-black text-sm'
                  }
                >
                  {category.name}
                </Text>
              </Pressable>
            );
          })}

          <Pressable
            onPress={openCreateModal}
            className="rounded-full px-4 py-2 bg-white border border-dashed border-neutral-400"
          >
            <Text className="font-poppins-medium text-brand-black text-sm">
              + Adicionar
            </Text>
          </Pressable>
        </View>
      )}

      <Modal
        visible={modalMode !== 'closed'}
        transparent
        animationType="fade"
        onRequestClose={closeModal}
      >
        <View className="flex-1 bg-black/50 justify-center px-6">
          <View className="bg-white rounded-3xl p-6 w-full max-w-md self-center">
            {modalMode === 'actions' && activeCategory ? (
              <>
                <Text className="font-poppins-semibold text-brand-black text-lg">
                  {activeCategory.name}
                </Text>
                <Text className="font-poppins text-brand-muted text-xs mt-1 mb-5">
                  Escolha uma ação para esta categoria
                </Text>

                {modalError ? (
                  <Text className="font-poppins text-red-600 text-xs mb-4">
                    {modalError}
                  </Text>
                ) : null}

                <Pressable
                  onPress={openRenameModal}
                  disabled={isSubmitting}
                  className="bg-brand-black rounded-full py-3.5 items-center mb-3"
                >
                  <Text className="font-poppins-semibold text-white text-sm">
                    Editar nome
                  </Text>
                </Pressable>

                <Pressable
                  onPress={() => void handleArchive()}
                  disabled={isSubmitting}
                  className="bg-brand-surface border border-brand-border rounded-full py-3.5 items-center mb-3"
                >
                  {isSubmitting ? (
                    <ActivityIndicator color="#0A0A0A" />
                  ) : (
                    <Text className="font-poppins-medium text-brand-black text-sm">
                      Arquivar categoria
                    </Text>
                  )}
                </Pressable>

                <Pressable
                  onPress={closeModal}
                  disabled={isSubmitting}
                  className="py-2.5 items-center"
                >
                  <Text className="font-poppins text-brand-muted text-sm">
                    Cancelar
                  </Text>
                </Pressable>
              </>
            ) : (
              <>
                <Text className="font-poppins-semibold text-brand-black text-lg">
                  {lastFormMode === 'create' ? 'Nova categoria' : 'Editar categoria'}
                </Text>
                <Text className="font-poppins text-brand-muted text-xs mt-1 mb-4">
                  {lastFormMode === 'create'
                    ? `Será criada como categoria de ${type === 'EXPENSE' ? 'despesa' : 'receita'}.`
                    : 'Informe o novo nome da categoria.'}
                </Text>

                <TextInput
                  value={nameInput}
                  onChangeText={setNameInput}
                  placeholder="Nome da categoria"
                  placeholderTextColor="#9CA3AF"
                  autoFocus
                  editable={!isSubmitting}
                  onSubmitEditing={() =>
                    void (lastFormMode === 'create' ? handleCreate() : handleRename())
                  }
                  className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                />

                {modalError ? (
                  <Text className="font-poppins text-red-600 text-xs mt-2">
                    {modalError}
                  </Text>
                ) : null}

                <View className="flex-row gap-3 mt-5">
                  <Pressable
                    onPress={closeModal}
                    disabled={isSubmitting}
                    className="flex-1 bg-brand-surface border border-brand-border rounded-full py-3 items-center"
                  >
                    <Text className="font-poppins-medium text-brand-black text-sm">
                      Cancelar
                    </Text>
                  </Pressable>

                  <Pressable
                    onPress={() =>
                      void (modalMode === 'create' ? handleCreate() : handleRename())
                    }
                    disabled={isSubmitting}
                    className="flex-1 bg-brand-black rounded-full py-3 items-center"
                  >
                    {isSubmitting ? (
                      <ActivityIndicator color="#FFFFFF" />
                    ) : (
                      <Text className="font-poppins-semibold text-white text-sm">
                        Salvar
                      </Text>
                    )}
                  </Pressable>
                </View>
              </>
            )}
          </View>
        </View>
      </Modal>
    </View>
  );
}
