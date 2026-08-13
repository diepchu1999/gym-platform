import { z } from "zod";

export function pageSchema<T>(itemSchema: z.ZodType<T>) {
  return z.object({
    items: z.array(itemSchema),
    total: z.number(),
    page: z.number(),
    size: z.number(),
    totalPages: z.number(),
    hasNext: z.boolean(),
    hasPrevious: z.boolean()
  });
}

export function listSchema<T>(itemSchema: z.ZodType<T>) {
  return z.object({ items: z.array(itemSchema), total: z.number() });
}
