import type { MenuEntity } from '../domain/entities.ts';
import { EntityNotFoundException } from '../domain/exceptions.ts';
import type { IMenuRepository, IRepository } from '../domain/repositories.ts';

export class InMemoryRepository<T extends { id: number }> implements IRepository<T, number> {
  protected items = new Map<number, T>();
  protected seq = 1;

  async findById(id: number): Promise<T | null> {
    return this.items.get(id) ?? null;
  }

  async findAll(): Promise<T[]> {
    return Array.from(this.items.values());
  }

  async save(entity: Omit<T, 'id' | 'createdAt' | 'updatedAt'>): Promise<T> {
    const id = this.seq++;
    const now = new Date();
    const record = {
      ...entity,
      id,
      createdAt: now,
      updatedAt: now,
    } as unknown as T;
    this.items.set(id, record);
    return record;
  }

  async update(id: number, partial: Partial<T>): Promise<T> {
    const existing = this.items.get(id);
    if (!existing) throw new EntityNotFoundException('Entity', id);
    const updated = { ...existing, ...partial, id } as T;
    this.items.set(id, updated);
    return updated;
  }

  async delete(id: number): Promise<void> {
    this.items.delete(id);
  }
}

export class InMemoryMenuRepository
  extends InMemoryRepository<MenuEntity>
  implements IMenuRepository {}
