/// <reference types="node" />
// Chạy: node --test src/features/lien-co-so/lib/schedule.test.ts
import assert from 'node:assert/strict'
import { test } from 'node:test'

import { firstOverlap } from './schedule.ts'

const slot = (thu: number, tietBatDau: number, soTiet: number, tuanBatDau = 1, tuanKetThuc = 15) => ({
  thu,
  tietBatDau,
  soTiet,
  phongHoc: null,
  tuanBatDau,
  tuanKetThuc,
})

test('firstOverlap: trùng thứ, chồng tiết VÀ chồng tuần mới là trùng lịch', () => {
  const ban = slot(3, 1, 3) // T3 tiết 1–3, tuần 1–15
  assert.equal(firstOverlap([slot(3, 3, 2)], [ban]), ban) // chạm đúng tiết 3
  assert.equal(firstOverlap([slot(3, 4, 2)], [ban]), null) // nối tiếp, không chồng
  assert.equal(firstOverlap([slot(4, 1, 3)], [ban]), null) // khác thứ
  assert.equal(firstOverlap([slot(3, 1, 3, 16, 20)], [ban]), null) // khác tuần
  assert.equal(firstOverlap([slot(3, 1, 3, 15, 20)], [ban]), ban) // chạm đúng tuần 15
  assert.equal(firstOverlap([], [ban]), null)
})
