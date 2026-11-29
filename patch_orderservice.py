import re

with open('backend/src/main/java/tz/mtanav/order/OrderService.java', 'r') as f:
    content = f.read()

# Add imports
content = content.replace(
    'import tz.mtanav.product.*;',
    'import tz.mtanav.product.*;\nimport tz.mtanav.business.BusinessSettings;\nimport tz.mtanav.business.BusinessSettingsRepository;'
)

# Add repository injection
content = content.replace(
    'private final ProductVariantRepository productVariantRepository;',
    'private final ProductVariantRepository productVariantRepository;\n    private final BusinessSettingsRepository businessSettingsRepository;'
)

# Add check in createOrder
check_code = '''
        BusinessSettings settings = businessSettingsRepository.findById(business.getId()).orElse(null);
        if (settings != null && settings.isPaused()) {
            throw new IllegalStateException("Cannot create order. The shop is currently paused.");
        }
'''

content = content.replace(
    'Order order = Order.builder()',
    check_code + '\n        Order order = Order.builder()'
)

with open('backend/src/main/java/tz/mtanav/order/OrderService.java', 'w') as f:
    f.write(content)
