import { expect, test } from '@playwright/test';

test('displays the boxplot and reloads it with HTMX', async ({ page }) => {
  const chart = page.locator('#chart');
  const image = chart.getByRole('img', { name: /アイスクリーム・シャーベットの月別支出の箱ひげ図/ });
  const reload = page.getByRole('button', { name: 'CSVを再読み込み', exact: true });

  await test.step('Display the decoded chart on initial load', async () => {
    await page.goto('/');
    await expect(page.getByRole('heading', { name: '家計調査の箱ひげ図', exact: true })).toBeVisible();
    await expect(image).toBeVisible();
    await expect.poll(() => image.evaluate((element) => element.naturalWidth)).toBeGreaterThan(0);
  });

  await test.step('Replace the chart without navigating', async () => {
    const initialImage = await image.elementHandle();
    const initialDocument = await page.evaluate(() => performance.timeOrigin);
    const [response] = await Promise.all([
      page.waitForResponse('/chart'),
      reload.click(),
    ]);

    expect(response.status()).toBe(200);
    expect(response.request().headers()['hx-request']).toBe('true');
    await expect(chart.locator('figcaption')).toHaveText('CSVを再読み込みしました。');
    expect(await initialImage.evaluate((element) => element.isConnected)).toBe(false);
    expect(await page.evaluate(() => performance.timeOrigin)).toBe(initialDocument);
    await expect(image).toBeVisible();
    await expect.poll(() => image.evaluate((element) => element.naturalWidth)).toBeGreaterThan(0);
  });
});
